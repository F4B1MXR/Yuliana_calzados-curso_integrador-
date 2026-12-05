package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.DetalleVentaWeb;
import com.example.avance_n2.models.PerfilClienteForm;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.DetalleVentaWebRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.validators.UsuarioValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@ExtendWith(MockitoExtension.class)
class PerfilClienteControllerTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private VentaWebRepository ventaWebRepository;

    @Mock
    private DetalleVentaWebRepository detalleVentaWebRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new PerfilClienteController(
                        clienteRepository,
                        usuarioRepository,
                        ventaWebRepository,
                        detalleVentaWebRepository,
                        new UsuarioValidator(usuarioRepository),
                        passwordEncoder
                ))
                .setValidator(validator)
                .build();
    }

    @Test
    void verPerfilMuestraLosDatosDelClienteDeLaSesion() throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        Cliente cliente = cliente(usuario);
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        PageRequest.of(0, 5)))
                .thenReturn(Page.empty(PageRequest.of(0, 5)));

        PerfilClienteForm perfil = (PerfilClienteForm) mockMvc
                .perform(get("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14)))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/perfil"))
                .andReturn()
                .getModelAndView()
                .getModel()
                .get("perfil");

        assertEquals("ana@ejemplo.com", perfil.getCorreoUsu());
        assertEquals("Ana", perfil.getNombre());
        assertEquals("Lopez", perfil.getApellido());
        assertEquals("987654321", perfil.getTelefono());
    }

    @Test
    void verPerfilCargaPedidosYProductosDelClienteAutenticado()
            throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        Cliente cliente = cliente(usuario);
        VentaWeb pedido = new VentaWeb();
        pedido.setIdVentaWeb(101);
        pedido.setFechaVentWeb(LocalDateTime.of(2026, 12, 1, 10, 30));
        pedido.setEstadoVentWeb("Pendiente");
        pedido.setEstadoPagoWeb("Pagado");
        pedido.setTotalVentWeb(new BigDecimal("125.00"));

        Producto producto = new Producto();
        producto.setModeloProd("Mocasin");
        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setProducto(producto);
        variacion.setColorPv("Negro");
        variacion.setTalla("37");

        DetalleVentaWeb detalle = new DetalleVentaWeb();
        detalle.setVentaWeb(pedido);
        detalle.setVariacion(variacion);
        detalle.setCantidad(1);
        detalle.setSubtotal(new BigDecimal("110.00"));

        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        PageRequest.of(0, 5)))
                .thenReturn(new PageImpl<>(
                        List.of(pedido),
                        PageRequest.of(0, 5),
                        1
                ));
        when(detalleVentaWebRepository.findByVentaWebIdsWithProducto(
                List.of(101)))
                .thenReturn(List.of(detalle));

        Map<?, ?> model = mockMvc
                .perform(get("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14)))
                .andExpect(status().isOk())
                .andReturn()
                .getModelAndView()
                .getModel();

        Page<?> pedidos = (Page<?>) model.get("pedidos");
        assertEquals(List.of(pedido), pedidos.getContent());
        Map<?, ?> detallesPorPedido =
                (Map<?, ?>) model.get("detallesPorPedido");
        List<?> detalles = (List<?>) detallesPorPedido.get(101);
        DetalleVentaWeb detalleCargado = (DetalleVentaWeb) detalles.get(0);
        assertEquals("Mocasin",
                detalleCargado.getVariacion().getProducto().getModeloProd());
        assertEquals("Negro", detalleCargado.getVariacion().getColorPv());
        assertEquals("37", detalleCargado.getVariacion().getTalla());
        verify(ventaWebRepository)
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        PageRequest.of(0, 5)
                );
    }

    @Test
    void verPerfilCargaLaPaginaDePedidosSolicitada() throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        Cliente cliente = cliente(usuario);
        VentaWeb pedido = new VentaWeb();
        pedido.setIdVentaWeb(106);
        PageRequest paginaSolicitada = PageRequest.of(8, 5);
        PageRequest ultimaPagina = PageRequest.of(1, 5);
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        paginaSolicitada))
                .thenReturn(new PageImpl<>(
                        List.of(),
                        paginaSolicitada,
                        6
                ));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        ultimaPagina))
                .thenReturn(new PageImpl<>(
                        List.of(pedido),
                        ultimaPagina,
                        6
                ));
        when(detalleVentaWebRepository.findByVentaWebIdsWithProducto(
                List.of(106)))
                .thenReturn(List.of());

        Page<?> pedidos = (Page<?>) mockMvc
                .perform(get("/mi-perfil")
                        .param("pagina", "8")
                        .sessionAttr("usuarioSesion", sesionCliente(14)))
                .andExpect(status().isOk())
                .andReturn()
                .getModelAndView()
                .getModel()
                .get("pedidos");

        assertEquals(1, pedidos.getNumber());
        assertEquals(List.of(pedido), pedidos.getContent());
        verify(ventaWebRepository)
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        ultimaPagina
                );
    }

    @Test
    void guardarPerfilActualizaLaCuentaAutenticada() throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        Cliente cliente = cliente(usuario);
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(usuarioRepository.findByCorreoUsu("ana.nueva@ejemplo.com"))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14))
                        .param("correoUsu", "ANA.NUEVA@EJEMPLO.COM")
                        .param("nombre", "Ana María")
                        .param("apellido", "López")
                        .param("telefono", "900000001"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mi-perfil"));

        assertEquals("ana.nueva@ejemplo.com", usuario.getCorreoUsu());
        assertEquals("Ana María", cliente.getNombreCli());
        assertEquals("López", cliente.getApellidoCli());
        assertEquals("900000001", cliente.getTelefonoCli());
        verify(usuarioRepository).save(usuario);
        verify(clienteRepository).save(cliente);
    }

    @Test
    void guardarPerfilCambiaLaContrasenaConLaActualVerificada()
            throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        usuario.setContrasenaUsu(passwordEncoder.encode("ClaveActual1"));
        Cliente cliente = cliente(usuario);
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));

        mockMvc.perform(post("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14))
                        .param("correoUsu", "ana@ejemplo.com")
                        .param("nombre", "Ana")
                        .param("apellido", "Lopez")
                        .param("telefono", "987654321")
                        .param("contrasenaActual", "ClaveActual1")
                        .param("contrasenaNueva", "NuevaClave2")
                        .param("confirmarContrasena", "NuevaClave2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mi-perfil"));

        assertTrue(passwordEncoder.matches(
                "NuevaClave2",
                usuario.getContrasenaUsu()
        ));
        assertNotEquals("ClaveActual1", usuario.getContrasenaUsu());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void guardarPerfilRechazaContrasenaActualIncorrecta() throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        String hashActual = passwordEncoder.encode("ClaveActual1");
        usuario.setContrasenaUsu(hashActual);
        Cliente cliente = cliente(usuario);
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        PageRequest.of(0, 5)))
                .thenReturn(Page.empty(PageRequest.of(0, 5)));

        mockMvc.perform(post("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14))
                        .param("correoUsu", "ana@ejemplo.com")
                        .param("nombre", "Ana")
                        .param("apellido", "Lopez")
                        .param("telefono", "987654321")
                        .param("contrasenaActual", "Incorrecta1")
                        .param("contrasenaNueva", "NuevaClave2")
                        .param("confirmarContrasena", "NuevaClave2"))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/perfil"));

        assertEquals(hashActual, usuario.getContrasenaUsu());
        verify(usuarioRepository, never()).save(usuario);
    }

    @Test
    void guardarPerfilRechazaCorreoDeOtraCuenta() throws Exception {
        Usuario usuario = usuario(14, "ana@ejemplo.com");
        Cliente cliente = cliente(usuario);
        Usuario otroUsuario = usuario(15, "ocupado@ejemplo.com");
        when(clienteRepository.findById(14)).thenReturn(Optional.of(cliente));
        when(ventaWebRepository
                .findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
                        14,
                        PageRequest.of(0, 5)))
                .thenReturn(Page.empty(PageRequest.of(0, 5)));
        when(usuarioRepository.findByCorreoUsu("ocupado@ejemplo.com"))
                .thenReturn(Optional.of(otroUsuario));

        mockMvc.perform(post("/mi-perfil")
                        .sessionAttr("usuarioSesion", sesionCliente(14))
                        .param("correoUsu", "ocupado@ejemplo.com")
                        .param("nombre", "Ana")
                        .param("apellido", "Lopez")
                        .param("telefono", "987654321"))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/perfil"));

        verify(usuarioRepository, never()).save(usuario);
        verify(clienteRepository, never()).save(cliente);
    }

    @Test
    void perfilNoEstaDisponibleParaOtrosRoles() throws Exception {
        mockMvc.perform(get("/mi-perfil")
                        .sessionAttr(
                                "usuarioSesion",
                                new SesionUsuario(
                                        14,
                                        "admin@ejemplo.com",
                                        "Admin",
                                        "Administrador"
                                )
                        ))
                .andExpect(status().isForbidden());
    }

    private Cliente cliente(Usuario usuario) {
        Cliente cliente = new Cliente();
        cliente.setIdCliente(usuario.getIdUsuario());
        cliente.setUsuario(usuario);
        cliente.setNombreCli("Ana");
        cliente.setApellidoCli("Lopez");
        cliente.setTelefonoCli("987654321");
        return cliente;
    }

    private Usuario usuario(Integer id, String correo) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setCorreoUsu(correo);
        usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
        return usuario;
    }

    private SesionUsuario sesionCliente(Integer id) {
        return new SesionUsuario(
                id,
                "ana@ejemplo.com",
                "Ana Lopez",
                "Cliente"
        );
    }
}
