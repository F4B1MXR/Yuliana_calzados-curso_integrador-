package com.example.avance_n2.services;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.RecuperarContrasenaForm;
import com.example.avance_n2.models.RegistroClienteForm;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.UsuarioRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Lógica de autenticación y registro de clientes (capa de servicio).
 */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AuthService(
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
    }

    // "¿Olvidaste tu contraseña?" (solo clientes): cambia la contraseña si el
    // correo y el teléfono registrados coinciden. Devuelve los datos de sesión
    // para entrar directo, o null si no coinciden.
    @Transactional
    public SesionUsuario restablecerContrasena(RecuperarContrasenaForm formulario) {
        String correo = formulario.getCorreo() == null
            ? "" : formulario.getCorreo().trim().toLowerCase(Locale.ROOT);
        String telefono = formulario.getTelefono() == null
            ? "" : formulario.getTelefono().trim();

        Usuario usuario = usuarioRepository.findByCorreoUsu(correo).orElse(null);
        if (usuario == null
                || usuario.getTrabajador() != null
                || usuario.getCliente() == null
                || usuario.getEstadoUsu() != Usuario.EstadoUsuario.Activo) {
            return null;
        }
        Cliente cliente = usuario.getCliente();
        if (cliente.getTelefonoCli() == null
                || !telefono.equals(cliente.getTelefonoCli().trim())) {
            return null;
        }

        usuario.setContrasenaUsu(passwordEncoder.encode(formulario.getContrasena()));
        usuarioRepository.save(usuario);

        return new SesionUsuario(
            usuario.getIdUsuario(),
            usuario.getCorreoUsu(),
            (cliente.getNombreCli() + " " + cliente.getApellidoCli()).trim(),
            "Cliente"
        );
    }

    @Transactional
    // Registra al cliente y devuelve sus datos de sesión para entrar directamente
    public SesionUsuario registrarCliente(RegistroClienteForm formulario) {
        String correo = formulario.getCorreo().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreoUsu(correo)) {
            throw new CorreoRegistradoException();
        }

        Usuario usuario = new Usuario();
        usuario.setCorreoUsu(correo);
        usuario.setContrasenaUsu(
            passwordEncoder.encode(formulario.getContrasena())
        );
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
        usuarioRepository.save(usuario);

        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        cliente.setNombreCli(formulario.getNombre().trim());
        cliente.setApellidoCli(formulario.getApellido().trim());
        cliente.setTelefonoCli(formulario.getTelefono().trim());
        String direccion = formulario.getDireccion() == null
            ? "" : formulario.getDireccion().trim();
        cliente.setDireccionCli(direccion.isEmpty() ? null : direccion);
        clienteRepository.save(cliente);

        return new SesionUsuario(
            usuario.getIdUsuario(),
            correo,
            (cliente.getNombreCli() + " " + cliente.getApellidoCli()).trim(),
            "Cliente"
        );
    }

    @Transactional(readOnly = true)
    public SesionUsuario autenticar(
            String correoUsu, String contrasenaUsu) {

        if (correoUsu == null || correoUsu.isBlank()
                || contrasenaUsu == null || contrasenaUsu.isBlank()) {
            return null;
        }

        return usuarioRepository.findByCorreoUsu(correoUsu.trim())
            .filter(usuario ->
                usuario.getEstadoUsu() == Usuario.EstadoUsuario.Activo)
            .filter(usuario ->
                usuario.getContrasenaUsu() != null
                && passwordEncoder.matches(
                    contrasenaUsu,
                    usuario.getContrasenaUsu()))
            .map(this::crearSesion)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public SesionUsuario obtenerSesionUsuario(String correoUsu) {
        if (correoUsu == null || correoUsu.isBlank()) {
            return null;
        }

        return usuarioRepository
            .findByCorreoUsu(correoUsu.trim().toLowerCase(Locale.ROOT))
            .filter(usuario ->
                usuario.getEstadoUsu() == Usuario.EstadoUsuario.Activo)
            .map(this::crearSesion)
            .orElse(null);
    }

    private SesionUsuario crearSesion(Usuario usuario) {

        Trabajador trabajador = usuario.getTrabajador();
        Cliente cliente = usuario.getCliente();

        if (trabajador != null && trabajador.getCargoTra() != null) {

            String nombre = trabajador.getNombreTra();
            String apellido = trabajador.getApellidoTra();

            String nombreCompleto =
                (nombre == null ? "" : nombre) +
                (apellido == null || apellido.isBlank()
                    ? "" : " " + apellido);

            return new SesionUsuario(
                usuario.getIdUsuario(),
                usuario.getCorreoUsu(),
                nombreCompleto.trim(),
                trabajador.getCargoTra().name()
            );
        }

        if (cliente != null) {

            String nombre = cliente.getNombreCli();
            String apellido = cliente.getApellidoCli();

            String nombreCompleto =
                (nombre == null ? "" : nombre) +
                (apellido == null || apellido.isBlank()
                    ? "" : " " + apellido);

            return new SesionUsuario(
                usuario.getIdUsuario(),
                usuario.getCorreoUsu(),
                nombreCompleto.trim(),
                "Cliente"
            );
        }

        // Si no tiene un perfil válido, no permitimos iniciar sesión.
        return null;
    }

    public static class CorreoRegistradoException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
