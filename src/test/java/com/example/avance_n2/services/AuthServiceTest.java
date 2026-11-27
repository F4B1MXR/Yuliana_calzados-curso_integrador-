package com.example.avance_n2.services;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.RegistroClienteForm;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.services.AuthService.CorreoRegistradoException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ClienteRepository clienteRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, clienteRepository);
    }

    @Test
    void registraClienteNormalizaDatosYGuardaUsuarioYCliente() {
        RegistroClienteForm formulario = new RegistroClienteForm();
        formulario.setCorreo("  Cliente@Ejemplo.COM ");
        formulario.setContrasena("claveSegura");
        formulario.setNombre("  Ana ");
        formulario.setApellido("  Torres ");
        formulario.setTelefono(" 987654321 ");

        when(usuarioRepository.existsByCorreoUsu("cliente@ejemplo.com"))
            .thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        authService.registrarCliente(formulario);

        ArgumentCaptor<Usuario> usuarioCaptor =
            ArgumentCaptor.forClass(Usuario.class);
        ArgumentCaptor<Cliente> clienteCaptor =
            ArgumentCaptor.forClass(Cliente.class);

        verify(usuarioRepository).save(usuarioCaptor.capture());
        verify(clienteRepository).save(clienteCaptor.capture());

        Usuario usuario = usuarioCaptor.getValue();
        Cliente cliente = clienteCaptor.getValue();

        assertEquals("cliente@ejemplo.com", usuario.getCorreoUsu());
        assertEquals(Usuario.EstadoUsuario.Activo, usuario.getEstadoUsu());
        assertNotEquals("claveSegura", usuario.getContrasenaUsu());
        assertFalse(usuario.getContrasenaUsu().isBlank());
        assertEquals(usuario, cliente.getUsuario());
        assertEquals("Ana", cliente.getNombreCli());
        assertEquals("Torres", cliente.getApellidoCli());
        assertEquals("987654321", cliente.getTelefonoCli());
    }

    @Test
    void registraClienteRechazaCorreoDuplicado() {
        RegistroClienteForm formulario = new RegistroClienteForm();
        formulario.setCorreo("duplicado@ejemplo.com");
        formulario.setContrasena("claveSegura");
        formulario.setNombre("Ana");
        formulario.setApellido("Torres");
        formulario.setTelefono("987654321");

        when(usuarioRepository.existsByCorreoUsu("duplicado@ejemplo.com"))
            .thenReturn(true);

        assertThrows(
            CorreoRegistradoException.class,
            () -> authService.registrarCliente(formulario)
        );
        verify(usuarioRepository, never()).save(any());
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void autenticarRechazaCredencialesVacias() {
        assertNull(authService.autenticar("", "clave"));
        assertNull(authService.autenticar("correo@ejemplo.com", " "));
        assertNull(authService.autenticar(null, "clave"));
    }

    @Test
    void autenticarClienteConCredencialesValidas() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(42);
        usuario.setCorreoUsu("cliente@ejemplo.com");
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
        usuario.setContrasenaUsu(
            new BCryptPasswordEncoder().encode("claveSegura")
        );

        Cliente cliente = new Cliente();
        cliente.setNombreCli("Ana");
        cliente.setApellidoCli("Torres");
        usuario.setCliente(cliente);

        when(usuarioRepository.findByCorreoUsu("cliente@ejemplo.com"))
            .thenReturn(Optional.of(usuario));

        SesionUsuario sesion =
            authService.autenticar("cliente@ejemplo.com", "claveSegura");

        assertEquals(42, sesion.getIdUsuario());
        assertEquals("Ana Torres", sesion.getNombre());
        assertEquals("Cliente", sesion.getRol());
    }

    @Test
    void autenticarTrabajadorRetornaSuCargo() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(7);
        usuario.setCorreoUsu("vendedor@ejemplo.com");
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
        usuario.setContrasenaUsu(
            new BCryptPasswordEncoder().encode("claveSegura")
        );

        Trabajador trabajador = new Trabajador();
        trabajador.setNombreTra("Luis");
        trabajador.setApellidoTra("Perez");
        trabajador.setCargoTra(Trabajador.CargoTrabajador.Vendedor);
        usuario.setTrabajador(trabajador);

        when(usuarioRepository.findByCorreoUsu("vendedor@ejemplo.com"))
            .thenReturn(Optional.of(usuario));

        SesionUsuario sesion =
            authService.autenticar("vendedor@ejemplo.com", "claveSegura");

        assertEquals("Luis Perez", sesion.getNombre());
        assertEquals("Vendedor", sesion.getRol());
    }

    @Test
    void autenticarUsuarioInactivoRetornaNull() {
        Usuario usuario = new Usuario();
        usuario.setCorreoUsu("inactivo@ejemplo.com");
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Inactivo);
        usuario.setContrasenaUsu(
            new BCryptPasswordEncoder().encode("claveSegura")
        );

        when(usuarioRepository.findByCorreoUsu("inactivo@ejemplo.com"))
            .thenReturn(Optional.of(usuario));

        assertNull(
            authService.autenticar("inactivo@ejemplo.com", "claveSegura")
        );
    }
}
