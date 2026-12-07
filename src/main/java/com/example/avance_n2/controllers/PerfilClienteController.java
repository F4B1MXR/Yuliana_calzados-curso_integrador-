package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.DetalleVentaWeb;
import com.example.avance_n2.models.PerfilClienteForm;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.DetalleVentaWebRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.validators.UsuarioValidator;

import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Perfil del cliente: datos personales, cambio de contraseña y "Mis pedidos".
 */
@Controller
@RequestMapping("/mi-perfil")
public class PerfilClienteController {

    private static final int PEDIDOS_POR_PAGINA = 5;
    private static final Pattern REQUISITOS_CONTRASENA =
            Pattern.compile("^(?=.*[A-Z])(?=.*\\d).+$");

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final VentaWebRepository ventaWebRepository;
    private final DetalleVentaWebRepository detalleVentaWebRepository;
    private final UsuarioValidator usuarioValidator;
    private final PasswordEncoder passwordEncoder;

    public PerfilClienteController(
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            VentaWebRepository ventaWebRepository,
            DetalleVentaWebRepository detalleVentaWebRepository,
            UsuarioValidator usuarioValidator,
            PasswordEncoder passwordEncoder) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.ventaWebRepository = ventaWebRepository;
        this.detalleVentaWebRepository = detalleVentaWebRepository;
        this.usuarioValidator = usuarioValidator;
        this.passwordEncoder = passwordEncoder;
    }

    @InitBinder("perfil")
    public void prepararFormulario(WebDataBinder binder) {
        binder.registerCustomEditor(
                String.class,
                "correoUsu",
                new StringTrimmerEditor(true)
        );
        binder.registerCustomEditor(
                String.class,
                "nombre",
                new StringTrimmerEditor(true)
        );
        binder.registerCustomEditor(
                String.class,
                "apellido",
                new StringTrimmerEditor(true)
        );
        binder.registerCustomEditor(
                String.class,
                "telefono",
                new StringTrimmerEditor(true)
        );
        binder.registerCustomEditor(
                String.class,
                "direccion",
                new StringTrimmerEditor(true)
        );
    }

    @GetMapping
    public String verPerfil(
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            HttpSession session,
            Model model) {
        Cliente cliente = obtenerClienteSesion(session);
        model.addAttribute("perfil", crearFormulario(cliente));
        model.addAttribute("estadoCuenta", cliente.getUsuario().getEstadoUsu());
        agregarPedidos(cliente.getIdCliente(), model, pagina);
        return "clientes/perfil";
    }

    @PostMapping
    @Transactional
    public String guardarPerfil(
            @Valid @ModelAttribute("perfil") PerfilClienteForm formulario,
            BindingResult resultado,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Cliente cliente = obtenerClienteSesion(session);
        Usuario usuario = cliente.getUsuario();

        if (formulario.getCorreoUsu() != null) {
            formulario.setCorreoUsu(
                    formulario.getCorreoUsu().toLowerCase(Locale.ROOT)
            );
        }

        Usuario correoValidar = new Usuario();
        correoValidar.setIdUsuario(usuario.getIdUsuario());
        correoValidar.setCorreoUsu(formulario.getCorreoUsu());
        usuarioValidator.validate(correoValidar, resultado);

        boolean cambioContrasena = validarCambioContrasena(
                formulario,
                usuario,
                resultado
        );

        if (resultado.hasErrors()) {
            model.addAttribute("estadoCuenta", usuario.getEstadoUsu());
            agregarPedidos(cliente.getIdCliente(), model, 0);
            return "clientes/perfil";
        }

        usuario.setCorreoUsu(formulario.getCorreoUsu());
        cliente.setNombreCli(formulario.getNombre());
        cliente.setApellidoCli(formulario.getApellido());
        cliente.setTelefonoCli(formulario.getTelefono());
        cliente.setDireccionCli(formulario.getDireccion());
        if (cambioContrasena) {
            usuario.setContrasenaUsu(
                    passwordEncoder.encode(formulario.getContrasenaNueva())
            );
        }

        usuarioRepository.save(usuario);
        clienteRepository.save(cliente);

        String nombreCompleto = cliente.getNombreCli();
        if (cliente.getApellidoCli() != null) {
            nombreCompleto += " " + cliente.getApellidoCli();
        }
        session.setAttribute(
                "usuarioSesion",
                new SesionUsuario(
                        usuario.getIdUsuario(),
                        usuario.getCorreoUsu(),
                        nombreCompleto,
                        "Cliente"
                )
        );

        redirectAttributes.addFlashAttribute(
                "mensajePerfil",
                cambioContrasena
                        ? "Tus datos y contraseña se actualizaron correctamente."
                        : "Tu información se actualizó correctamente."
        );
        return "redirect:/mi-perfil";
    }

    private Cliente obtenerClienteSesion(HttpSession session) {
        SesionUsuario usuarioSesion =
                (SesionUsuario) session.getAttribute("usuarioSesion");
        if (usuarioSesion == null
                || !"Cliente".equals(usuarioSesion.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta página es solo para clientes."
            );
        }

        return clienteRepository.findById(usuarioSesion.getIdUsuario())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el perfil del cliente."
                ));
    }

    private PerfilClienteForm crearFormulario(Cliente cliente) {
        PerfilClienteForm formulario = new PerfilClienteForm();
        formulario.setCorreoUsu(cliente.getUsuario().getCorreoUsu());
        formulario.setNombre(cliente.getNombreCli());
        formulario.setApellido(cliente.getApellidoCli());
        formulario.setTelefono(cliente.getTelefonoCli());
        formulario.setDireccion(cliente.getDireccionCli());
        return formulario;
    }

    private boolean validarCambioContrasena(
            PerfilClienteForm formulario,
            Usuario usuario,
            BindingResult resultado) {
        String actual = formulario.getContrasenaActual();
        String nueva = formulario.getContrasenaNueva();
        String confirmar = formulario.getConfirmarContrasena();
        boolean cambioSolicitado = tieneTexto(actual)
                || tieneTexto(nueva)
                || tieneTexto(confirmar);

        if (!cambioSolicitado) {
            return false;
        }

        if (!tieneTexto(actual)) {
            resultado.rejectValue(
                    "contrasenaActual",
                    "contrasena.actual.obligatoria",
                    "Ingresa tu contraseña actual."
            );
        } else if (usuario.getContrasenaUsu() == null
                || !passwordEncoder.matches(
                        actual,
                        usuario.getContrasenaUsu())) {
            resultado.rejectValue(
                    "contrasenaActual",
                    "contrasena.actual.invalida",
                    "La contraseña actual no es correcta."
            );
        }

        if (!tieneTexto(nueva)) {
            resultado.rejectValue(
                    "contrasenaNueva",
                    "contrasena.nueva.obligatoria",
                    "Ingresa una nueva contraseña."
            );
        } else {
            if (nueva.length() < 8) {
                resultado.rejectValue(
                        "contrasenaNueva",
                        "contrasena.nueva.corta",
                        "La contraseña debe tener al menos 8 caracteres."
                );
            }
            if (!REQUISITOS_CONTRASENA.matcher(nueva).matches()) {
                resultado.rejectValue(
                        "contrasenaNueva",
                        "contrasena.nueva.insegura",
                        "Incluye al menos una mayúscula y un número."
                );
            }
        }

        if (!tieneTexto(confirmar)) {
            resultado.rejectValue(
                    "confirmarContrasena",
                    "contrasena.confirmacion.obligatoria",
                    "Confirma tu nueva contraseña."
            );
        } else if (nueva != null && !nueva.equals(confirmar)) {
            resultado.rejectValue(
                    "confirmarContrasena",
                    "contrasena.confirmacion.distinta",
                    "Las contraseñas no coinciden."
            );
        }

        return true;
    }

    private boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private void agregarPedidos(
            Integer idCliente,
            Model model,
            int paginaSolicitada) {
        int paginaSegura = Math.max(0, paginaSolicitada);
        Page<VentaWeb> pedidos = ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        idCliente,
                        PageRequest.of(paginaSegura, PEDIDOS_POR_PAGINA)
                );
        if (paginaSegura > 0 && pedidos.isEmpty()
                && pedidos.getTotalElements() > 0) {
            paginaSegura = pedidos.getTotalPages() - 1;
            pedidos = ventaWebRepository
                    .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                            idCliente,
                            PageRequest.of(paginaSegura, PEDIDOS_POR_PAGINA)
                    );
        }

        Map<Integer, List<DetalleVentaWeb>> detallesPorPedido =
                new LinkedHashMap<>();

        for (VentaWeb pedido : pedidos.getContent()) {
            detallesPorPedido.put(
                    pedido.getIdVentaWeb(),
                    new ArrayList<>()
            );
        }

        if (pedidos.hasContent()) {
            List<Integer> idVentas = pedidos.stream()
                    .map(VentaWeb::getIdVentaWeb)
                    .toList();
            for (DetalleVentaWeb detalle : detalleVentaWebRepository
                    .findByVentaWebIdsWithProducto(idVentas)) {
                detallesPorPedido.get(
                        detalle.getVentaWeb().getIdVentaWeb()
                ).add(detalle);
            }
        }

        model.addAttribute("pedidos", pedidos);
        model.addAttribute("detallesPorPedido", detallesPorPedido);
    }
}
