package com.example.avance_n2.controllers;

import com.example.avance_n2.models.RecuperarContrasenaForm;
import com.example.avance_n2.models.RegistroClienteForm;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.services.AuthService;
import com.example.avance_n2.services.IntentosLoginService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de autenticación: login, registro de clientes, cierre de sesión y recuperación de contraseña.
 */
@Controller
public class AuthController {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final AuthService authService;
    private IntentosLoginService intentosLoginService = new IntentosLoginService();
    private final SecurityContextRepository securityContextRepository =
        new HttpSessionSecurityContextRepository();

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String mostrarLogin(HttpSession session) {

        SesionUsuario usuario =
            (SesionUsuario) session.getAttribute("usuarioSesion");

        if (usuario != null) {
            return redirigirPorRol(usuario);
        }

        return "login";
    }

    @Autowired(required = false)
    void setIntentosLoginService(IntentosLoginService intentosLoginService) {
        this.intentosLoginService = intentosLoginService;
    }

    @GetMapping("/recuperar-contrasena")
    public String mostrarRecuperar(Model model) {
        model.addAttribute("recuperar", new RecuperarContrasenaForm());
        return "recuperar-contrasena";
    }

    @PostMapping("/recuperar-contrasena")
    public String recuperarContrasena(
            @Valid @ModelAttribute("recuperar") RecuperarContrasenaForm formulario,
            BindingResult resultado,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        if (formulario.getContrasena() != null
                && !formulario.getContrasena().equals(formulario.getConfirmarContrasena())
                && !resultado.hasFieldErrors("confirmarContrasena")) {
            resultado.rejectValue("confirmarContrasena", "contrasena.distinta",
                "Las contraseñas no coinciden");
        }

        if (resultado.hasErrors()) {
            return "recuperar-contrasena";
        }

        SesionUsuario cliente = authService.restablecerContrasena(formulario);
        if (cliente == null) {
            SEGURIDAD.warn("Recuperar contraseña fallido: correo={} ip={}",
                formulario.getCorreo(), request.getRemoteAddr());
            resultado.reject("datos.incorrectos",
                "El correo y el teléfono no coinciden con ninguna cuenta de cliente.");
            return "recuperar-contrasena";
        }

        intentosLoginService.registrarExito(formulario.getCorreo());
        SEGURIDAD.info("Contraseña restablecida: correo={} ip={}",
            formulario.getCorreo(), request.getRemoteAddr());
        // Entra directo a la tienda con la nueva contraseña
        iniciarSesion(cliente, request, response);
        redirectAttributes.addFlashAttribute("exito",
            "Tu contraseña se cambió exitosamente. Ya iniciaste sesión.");
        return "redirect:/index";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(HttpSession session, Model model) {
        SesionUsuario usuario =
            (SesionUsuario) session.getAttribute("usuarioSesion");

        if (usuario != null) {
            return redirigirPorRol(usuario);
        }

        model.addAttribute("registro", new RegistroClienteForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrarCliente(
            @Valid @ModelAttribute("registro") RegistroClienteForm formulario,
            BindingResult resultado,
            HttpSession session,
            HttpServletRequest request,
            HttpServletResponse response) {

        SesionUsuario usuario =
            (SesionUsuario) session.getAttribute("usuarioSesion");
        if (usuario != null) {
            return redirigirPorRol(usuario);
        }

        if (resultado.hasErrors()) {
            return "registro";
        }

        SesionUsuario nuevoCliente;
        try {
            nuevoCliente = authService.registrarCliente(formulario);
        } catch (AuthService.CorreoRegistradoException ex) {
            resultado.rejectValue(
                "correo",
                "correo.registrado",
                "Este correo ya tiene una cuenta"
            );
            return "registro";
        }

        if (nuevoCliente == null) {
            return "redirect:/login?registered";
        }

        iniciarSesion(nuevoCliente, request, response);
        return "redirect:/coleccion?bienvenida";
    }

    // Inicia sesión automáticamente después de crear la cuenta
    private void iniciarSesion(
            SesionUsuario usuario,
            HttpServletRequest request,
            HttpServletResponse response) {

        // Nuevo ID de sesión para evitar fijación de sesión
        request.getSession(true);
        request.changeSessionId();

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                usuario.getCorreo(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()))
            )
        );
        SecurityContextHolder.setContext(contexto);
        securityContextRepository.saveContext(contexto, request, response);

        request.getSession().setAttribute("usuarioSesion", usuario);
    }

    @PostMapping("/login")
    public String iniciarSesion(
            @RequestParam String correoUsu,
            @RequestParam String contrasenaUsu,
            HttpSession session) {

        SesionUsuario usuario =
            authService.autenticar(correoUsu, contrasenaUsu);

        if (usuario == null) {
            return "redirect:/login?error";
        }

        session.setAttribute("usuarioSesion", usuario);

        return redirigirPorRol(usuario);
    }

    @GetMapping("/logout")
    public String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout";
    }

    private String redirigirPorRol(SesionUsuario usuario) {

        if ("Administrador".equals(usuario.getRol())) {
            return "redirect:/admin";
        }

        if ("Vendedor".equals(usuario.getRol())) {
            return "redirect:/ventas-fisicas";
        }

        return "redirect:/index";
    }
}
