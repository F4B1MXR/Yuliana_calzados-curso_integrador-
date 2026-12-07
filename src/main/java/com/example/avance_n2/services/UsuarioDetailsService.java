package com.example.avance_n2.services;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.UsuarioRepository;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Carga los usuarios para Spring Security desde la base de datos.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final IntentosLoginService intentosLoginService;

    public UsuarioDetailsService(
            UsuarioRepository usuarioRepository,
            IntentosLoginService intentosLoginService) {
        this.usuarioRepository = usuarioRepository;
        this.intentosLoginService = intentosLoginService;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {
        String correo = username == null
            ? ""
            : username.trim().toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository.findByCorreoUsu(correo)
            .orElseThrow(() -> new UsernameNotFoundException(
                "Usuario no encontrado"));

        boolean activo =
            usuario.getEstadoUsu() == Usuario.EstadoUsuario.Activo;
        String rol = resolverRol(usuario);

        return User.builder()
            .username(usuario.getCorreoUsu())
            .password(usuario.getContrasenaUsu())
            .authorities(new SimpleGrantedAuthority("ROLE_" + rol))
            .disabled(!activo)
            // Bloqueada si está inactiva o tuvo demasiados intentos fallidos
            .accountLocked(!activo || intentosLoginService.estaBloqueado(correo))
            .build();
    }

    private String resolverRol(Usuario usuario) {
        Trabajador trabajador = usuario.getTrabajador();
        if (trabajador != null && trabajador.getCargoTra() != null) {
            return trabajador.getCargoTra().name();
        }

        Cliente cliente = usuario.getCliente();
        if (cliente != null) {
            return "Cliente";
        }

        throw new UsernameNotFoundException(
            "El usuario no tiene un perfil válido");
    }
}
