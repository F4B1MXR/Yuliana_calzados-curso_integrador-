
package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.models.UsuarioEdicionForm;
import com.example.avance_n2.models.UsuarioRegistroForm;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.validators.UsuarioValidator;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;

/**
 * Gestión unificada de usuarios (cuentas de clientes y trabajadores).
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final TrabajadorRepository trabajadorRepository;
    private final UsuarioValidator usuarioValidator;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UsuarioController(
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            TrabajadorRepository trabajadorRepository,
            UsuarioValidator usuarioValidator) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.trabajadorRepository = trabajadorRepository;
        this.usuarioValidator = usuarioValidator;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "usuarios/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("formulario", new UsuarioRegistroForm());
        return "usuarios/crear";
    }

    @PostMapping("/crear")
    @Transactional
    public String crear(
            @Valid @ModelAttribute("formulario")
                UsuarioRegistroForm formulario,
            BindingResult resultado,
            RedirectAttributes redirectAttributes) {

        if (formulario.getCorreoUsu() != null) {
            formulario.setCorreoUsu(
                formulario.getCorreoUsu().trim().toLowerCase(Locale.ROOT)
            );
            Usuario usuarioCorreo = new Usuario();
            usuarioCorreo.setCorreoUsu(formulario.getCorreoUsu());
            usuarioValidator.validate(usuarioCorreo, resultado);
        }

        if (!"Cliente".equals(formulario.getTipoPerfil())
                && !"Trabajador".equals(formulario.getTipoPerfil())) {
            resultado.rejectValue(
                "tipoPerfil",
                "tipoPerfil.invalido",
                "Selecciona si el usuario será cliente o trabajador"
            );
        }

        Trabajador.CargoTrabajador cargo = null;
        if ("Trabajador".equals(formulario.getTipoPerfil())) {
            try {
                cargo = Trabajador.CargoTrabajador.valueOf(
                    formulario.getCargo() == null
                        ? ""
                        : formulario.getCargo()
                );
            } catch (IllegalArgumentException ex) {
                resultado.rejectValue(
                    "cargo",
                    "cargo.obligatorio",
                    "Selecciona el cargo del trabajador"
                );
            }
        }

        if (resultado.hasErrors()) {
            return "usuarios/crear";
        }

        Usuario usuario = new Usuario();
        usuario.setCorreoUsu(formulario.getCorreoUsu());
        usuario.setContrasenaUsu(
            passwordEncoder.encode(formulario.getContrasenaUsu())
        );
        usuario.setEstadoUsu(formulario.getEstadoUsu());
        usuarioRepository.save(usuario);

        if ("Cliente".equals(formulario.getTipoPerfil())) {
            Cliente cliente = new Cliente();
            cliente.setUsuario(usuario);
            cliente.setNombreCli(formulario.getNombre().trim());
            cliente.setApellidoCli(formulario.getApellido().trim());
            cliente.setTelefonoCli(formulario.getTelefono().trim());
            clienteRepository.save(cliente);
            usuario.setCliente(cliente);
        } else {
            Trabajador trabajador = new Trabajador();
            trabajador.setUsuario(usuario);
            trabajador.setNombreTra(formulario.getNombre().trim());
            trabajador.setApellidoTra(formulario.getApellido().trim());
            trabajador.setTelefonoTra(formulario.getTelefono().trim());
            trabajador.setCargoTra(cargo);
            trabajadorRepository.save(trabajador);
            usuario.setTrabajador(trabajador);
        }

        redirectAttributes.addFlashAttribute("exito", "Usuario creado exitosamente.");
        return "redirect:/usuarios";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(
            @Valid @ModelAttribute("usuario")
                UsuarioEdicionForm formulario,
            BindingResult resultado,
            RedirectAttributes redirectAttributes) {

        if (formulario.getIdUsuario() == null) {
            return "usuarios/formulario";
        }

        Usuario usuario = usuarioRepository.findById(formulario.getIdUsuario())
            .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado: " + formulario.getIdUsuario()
            ));

        boolean esCliente = usuario.getCliente() != null;
        boolean esTrabajador = usuario.getTrabajador() != null;
        formulario.setTipoPerfil(
            esCliente ? "Cliente" : esTrabajador ? "Trabajador" : "Sin perfil"
        );

        if (formulario.getCorreoUsu() != null) {
            formulario.setCorreoUsu(
                formulario.getCorreoUsu().trim().toLowerCase(Locale.ROOT)
            );
        }
        Usuario correoValidar = new Usuario();
        correoValidar.setIdUsuario(usuario.getIdUsuario());
        correoValidar.setCorreoUsu(formulario.getCorreoUsu());
        usuarioValidator.validate(correoValidar, resultado);

        if (!esBlank(formulario.getContrasenaUsu())
                && formulario.getContrasenaUsu().length() < 8) {
            resultado.rejectValue(
                "contrasenaUsu",
                "contrasena.corta",
                "La contraseña debe tener al menos 8 caracteres"
            );
        }

        if (esCliente || esTrabajador) {
            validarDatoPerfil(
                formulario.getNombre(),
                "nombre",
                "El nombre es obligatorio",
                resultado
            );
            validarDatoPerfil(
                formulario.getApellido(),
                "apellido",
                "El apellido es obligatorio",
                resultado
            );
            validarDatoPerfil(
                formulario.getTelefono(),
                "telefono",
                "El teléfono es obligatorio",
                resultado
            );
        }

        Trabajador.CargoTrabajador cargo = null;
        if (esTrabajador) {
            try {
                cargo = Trabajador.CargoTrabajador.valueOf(
                    formulario.getCargo() == null
                        ? ""
                        : formulario.getCargo()
                );
            } catch (IllegalArgumentException ex) {
                resultado.rejectValue(
                    "cargo",
                    "cargo.obligatorio",
                    "Selecciona el cargo del trabajador"
                );
            }
        }

        if (resultado.hasErrors()) {
            return "usuarios/formulario";
        }

        usuario.setCorreoUsu(formulario.getCorreoUsu());
        usuario.setEstadoUsu(formulario.getEstadoUsu());
        if (!esBlank(formulario.getContrasenaUsu())) {
            usuario.setContrasenaUsu(
                passwordEncoder.encode(formulario.getContrasenaUsu())
            );
        }
        usuarioRepository.save(usuario);

        if (esCliente) {
            Cliente cliente = usuario.getCliente();
            cliente.setNombreCli(formulario.getNombre().trim());
            cliente.setApellidoCli(formulario.getApellido().trim());
            cliente.setTelefonoCli(formulario.getTelefono().trim());
            clienteRepository.save(cliente);
        } else if (esTrabajador) {
            Trabajador trabajador = usuario.getTrabajador();
            trabajador.setNombreTra(formulario.getNombre().trim());
            trabajador.setApellidoTra(formulario.getApellido().trim());
            trabajador.setTelefonoTra(formulario.getTelefono().trim());
            trabajador.setCargoTra(cargo);
            trabajadorRepository.save(trabajador);
        }

        redirectAttributes.addFlashAttribute("exito", "Usuario actualizado exitosamente.");
        return "redirect:/usuarios";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        Usuario usuario = usuarioRepository.findById(id)
            .orElseThrow(() ->
                new IllegalArgumentException("Usuario no encontrado: " + id));

        UsuarioEdicionForm formulario = new UsuarioEdicionForm();
        formulario.setIdUsuario(usuario.getIdUsuario());
        formulario.setCorreoUsu(usuario.getCorreoUsu());
        formulario.setEstadoUsu(usuario.getEstadoUsu());

        if (usuario.getCliente() != null) {
            formulario.setTipoPerfil("Cliente");
            formulario.setNombre(usuario.getCliente().getNombreCli());
            formulario.setApellido(usuario.getCliente().getApellidoCli());
            formulario.setTelefono(usuario.getCliente().getTelefonoCli());
        } else if (usuario.getTrabajador() != null) {
            Trabajador trabajador = usuario.getTrabajador();
            formulario.setTipoPerfil("Trabajador");
            formulario.setNombre(trabajador.getNombreTra());
            formulario.setApellido(trabajador.getApellidoTra());
            formulario.setTelefono(trabajador.getTelefonoTra());
            formulario.setCargo(
                trabajador.getCargoTra() == null
                    ? null
                    : trabajador.getCargoTra().name()
            );
        } else {
            formulario.setTipoPerfil("Sin perfil");
        }

        model.addAttribute("usuario", formulario);
        return "usuarios/formulario";
    }

    @PostMapping("/eliminar/{id}")
    @Transactional
    public String eliminar(@PathVariable Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
            .orElseThrow(() ->
                new IllegalArgumentException("Usuario no encontrado: " + id));

        if (usuario.getCliente() != null) {
            clienteRepository.delete(usuario.getCliente());
        }
        if (usuario.getTrabajador() != null) {
            trabajadorRepository.delete(usuario.getTrabajador());
        }
        usuarioRepository.delete(usuario);
        return "redirect:/usuarios";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String manejarErrorDeEliminacion(
            DataIntegrityViolationException exception,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        if (!request.getRequestURI().contains("/usuarios/eliminar/")) {
            throw exception;
        }

        redirectAttributes.addFlashAttribute(
            "errorUsuario",
            "No se puede eliminar esta cuenta porque tiene ventas o registros "
                + "asociados. Desactívala para conservar su historial."
        );
        return "redirect:/usuarios";
    }

    private void validarDatoPerfil(
            String valor, String campo, String mensaje,
            BindingResult resultado) {
        if (esBlank(valor)) {
            resultado.rejectValue(campo, campo + ".obligatorio", mensaje);
        }
    }

    private boolean esBlank(String valor) {
        return valor == null || valor.isBlank();
    }
}
