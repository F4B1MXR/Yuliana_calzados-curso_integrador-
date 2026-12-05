package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.models.UsuarioEdicionForm;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.validators.UsuarioValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private TrabajadorRepository trabajadorRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
            .standaloneSetup(new UsuarioController(
                usuarioRepository,
                clienteRepository,
                trabajadorRepository,
                new UsuarioValidator(usuarioRepository)
            ))
            .setValidator(validator)
            .build();
    }

    @Test
    void crearClienteGuardaCuentaYPerfilVinculados() throws Exception {
        when(usuarioRepository.findByCorreoUsu("cliente@ejemplo.com"))
            .thenReturn(Optional.empty());

        mockMvc.perform(post("/usuarios/crear")
                .param("correoUsu", "cliente@ejemplo.com")
                .param("contrasenaUsu", "ClaveSegura1")
                .param("estadoUsu", "Activo")
                .param("tipoPerfil", "Cliente")
                .param("nombre", "Ana")
                .param("apellido", "Lopez")
                .param("telefono", "987654321"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"));

        ArgumentCaptor<Usuario> usuarioCaptor =
            ArgumentCaptor.forClass(Usuario.class);
        ArgumentCaptor<Cliente> clienteCaptor =
            ArgumentCaptor.forClass(Cliente.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        verify(clienteRepository).save(clienteCaptor.capture());
        verify(trabajadorRepository, never()).save(any(Trabajador.class));

        Usuario usuario = usuarioCaptor.getValue();
        assertEquals(Usuario.EstadoUsuario.Activo, usuario.getEstadoUsu());
        assertTrue(new BCryptPasswordEncoder().matches(
            "ClaveSegura1",
            usuario.getContrasenaUsu()
        ));
        assertEquals("Ana", clienteCaptor.getValue().getNombreCli());
        assertEquals(usuario, clienteCaptor.getValue().getUsuario());
    }

    @Test
    void crearUsuarioRechazaContrasenaSinMayusculaONumero() throws Exception {
        mockMvc.perform(post("/usuarios/crear")
                .param("correoUsu", "cliente@ejemplo.com")
                .param("contrasenaUsu", "clavesegura")
                .param("estadoUsu", "Activo")
                .param("tipoPerfil", "Cliente")
                .param("nombre", "Ana")
                .param("apellido", "Lopez")
                .param("telefono", "987654321"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/crear"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void crearTrabajadorGuardaCargoSeleccionado() throws Exception {
        when(usuarioRepository.findByCorreoUsu("trabajador@ejemplo.com"))
            .thenReturn(Optional.empty());

        mockMvc.perform(post("/usuarios/crear")
                .param("correoUsu", "trabajador@ejemplo.com")
                .param("contrasenaUsu", "ClaveSegura1")
                .param("estadoUsu", "Inactivo")
                .param("tipoPerfil", "Trabajador")
                .param("nombre", "Luis")
                .param("apellido", "Perez")
                .param("telefono", "912345678")
                .param("cargo", "Vendedor"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"));

        ArgumentCaptor<Trabajador> trabajadorCaptor =
            ArgumentCaptor.forClass(Trabajador.class);
        verify(trabajadorRepository).save(trabajadorCaptor.capture());
        verify(clienteRepository, never()).save(any(Cliente.class));
        assertEquals(
            Trabajador.CargoTrabajador.Vendedor,
            trabajadorCaptor.getValue().getCargoTra()
        );
        assertEquals(
            "Luis",
            trabajadorCaptor.getValue().getNombreTra()
        );
    }

    @Test
    void trabajadorSinCargoRegresaAlFormularioSinCrearCuenta()
            throws Exception {
        when(usuarioRepository.findByCorreoUsu("trabajador@ejemplo.com"))
            .thenReturn(Optional.empty());

        mockMvc.perform(post("/usuarios/crear")
                .param("correoUsu", "trabajador@ejemplo.com")
                .param("contrasenaUsu", "ClaveSegura1")
                .param("estadoUsu", "Activo")
                .param("tipoPerfil", "Trabajador")
                .param("nombre", "Luis")
                .param("apellido", "Perez")
                .param("telefono", "912345678"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/crear"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(trabajadorRepository, never()).save(any(Trabajador.class));
    }

    @Test
    void editarMuestraDatosDelClienteAsociado() throws Exception {
        Usuario usuario = usuario(14, "cliente@ejemplo.com");
        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        cliente.setNombreCli("Ana");
        cliente.setApellidoCli("Lopez");
        cliente.setTelefonoCli("987654321");
        usuario.setCliente(cliente);
        when(usuarioRepository.findById(14)).thenReturn(Optional.of(usuario));

        UsuarioEdicionForm formulario = (UsuarioEdicionForm) mockMvc
            .perform(get("/usuarios/editar/14"))
            .andExpect(status().isOk())
            .andExpect(view().name("usuarios/formulario"))
            .andReturn()
            .getModelAndView()
            .getModel()
            .get("usuario");

        assertEquals("Cliente", formulario.getTipoPerfil());
        assertEquals("Ana", formulario.getNombre());
        assertEquals("Lopez", formulario.getApellido());
        assertEquals("987654321", formulario.getTelefono());
    }

    @Test
    void editarActualizaDatosDelTrabajadorYCargo() throws Exception {
        Usuario usuario = usuario(15, "trabajador@ejemplo.com");
        Trabajador trabajador = new Trabajador();
        trabajador.setUsuario(usuario);
        trabajador.setNombreTra("Luis");
        trabajador.setApellidoTra("Perez");
        trabajador.setTelefonoTra("912345678");
        trabajador.setCargoTra(Trabajador.CargoTrabajador.Vendedor);
        usuario.setTrabajador(trabajador);
        String contrasenaActual = usuario.getContrasenaUsu();
        when(usuarioRepository.findById(15)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByCorreoUsu("trabajador@ejemplo.com"))
            .thenReturn(Optional.of(usuario));

        mockMvc.perform(post("/usuarios/guardar")
                .param("idUsuario", "15")
                .param("correoUsu", "trabajador@ejemplo.com")
                .param("estadoUsu", "Inactivo")
                .param("nombre", "Luis Alberto")
                .param("apellido", "Perez")
                .param("telefono", "900000001")
                .param("cargo", "Administrador"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"));

        assertEquals(
            "Luis Alberto",
            trabajador.getNombreTra()
        );
        assertEquals(
            Trabajador.CargoTrabajador.Administrador,
            trabajador.getCargoTra()
        );
        assertEquals(Usuario.EstadoUsuario.Inactivo, usuario.getEstadoUsu());
        assertEquals(contrasenaActual, usuario.getContrasenaUsu());
        verify(trabajadorRepository).save(trabajador);
    }

    @Test
    void eliminarQuitaPerfilAntesDeLaCuenta() throws Exception {
        Usuario usuario = usuario(16, "cliente@ejemplo.com");
        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        usuario.setCliente(cliente);
        when(usuarioRepository.findById(16)).thenReturn(Optional.of(usuario));

        mockMvc.perform(post("/usuarios/eliminar/16"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"));

        verify(clienteRepository).delete(cliente);
        verify(usuarioRepository).delete(usuario);
    }

    @Test
    void eliminarConHistorialMuestraMensajeEnLaLista() throws Exception {
        Usuario usuario = usuario(17, "cliente@ejemplo.com");
        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        usuario.setCliente(cliente);
        when(usuarioRepository.findById(17)).thenReturn(Optional.of(usuario));
        doThrow(new DataIntegrityViolationException("venta asociada"))
            .when(clienteRepository).delete(cliente);

        mockMvc.perform(post("/usuarios/eliminar/17"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"))
            .andExpect(flash().attributeExists("errorUsuario"));

        verify(usuarioRepository, never()).delete(usuario);
    }

    private Usuario usuario(Integer id, String correo) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setCorreoUsu(correo);
        usuario.setContrasenaUsu(
            new BCryptPasswordEncoder().encode("clave-original")
        );
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
        return usuario;
    }
}
