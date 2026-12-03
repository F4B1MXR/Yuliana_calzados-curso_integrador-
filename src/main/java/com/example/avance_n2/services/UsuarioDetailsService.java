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

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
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
            .accountLocked(!activo)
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
