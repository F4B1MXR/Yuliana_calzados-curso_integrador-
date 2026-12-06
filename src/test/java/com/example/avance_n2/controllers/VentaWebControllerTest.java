package com.example.avance_n2.controllers;

import com.example.avance_n2.models.DetalleVentaWeb;
import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.repository.CarritoRepository;
import com.example.avance_n2.repository.DetalleVentaWebRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.repository.ZonaEnvioRepository;
import com.example.avance_n2.services.MercadoPagoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@ExtendWith(MockitoExtension.class)
class VentaWebControllerTest {

    @Mock
    private VentaWebRepository ventaWebRepository;

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private ProductoVariacionRepository variacionRepository;

    @Mock
    private DetalleVentaWebRepository detalleVentaWebRepository;

    @Mock
    private ZonaEnvioRepository zonaEnvioRepository;

    @Mock
    private MercadoPagoService mercadoPagoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new VentaWebController(
                        ventaWebRepository,
                        carritoRepository,
                        variacionRepository,
                        detalleVentaWebRepository,
                        zonaEnvioRepository,
                        mercadoPagoService
                ))
                .build();
    }

    @Test
    void listarPedidosMuestraLosEstadosDisponibles() throws Exception {
        when(ventaWebRepository.findAllByOrderByFechaVentWebDesc())
                .thenReturn(List.of(pedido(12)));

        mockMvc.perform(get("/ventas-web"))
                .andExpect(status().isOk())
                .andExpect(view().name("ventas-web/lista"))
                .andExpect(model().attributeExists("estadosPedido"));

        verify(ventaWebRepository).findAllByOrderByFechaVentWebDesc();
    }

    @Test
    void listarPedidosMarcaComoPagadoElPagoAprobadoEnMercadoPago() throws Exception {
        VentaWeb pedido = pedido(30);
        pedido.setMetodoPagoWeb("MercadoPago");
        pedido.setEstadoPagoWeb("Pendiente");
        pedido.setEstadoVentWeb("Pendiente");
        when(ventaWebRepository.findAllByOrderByFechaVentWebDesc())
                .thenReturn(List.of(pedido));
        when(mercadoPagoService.estaConfigurado()).thenReturn(true);
        when(mercadoPagoService.tienePagoAprobado(pedido)).thenReturn(true);

        mockMvc.perform(get("/ventas-web"))
                .andExpect(status().isOk());

        assertEquals("Pagado", pedido.getEstadoPagoWeb());
        assertEquals("En preparación", pedido.getEstadoVentWeb());
        verify(ventaWebRepository).save(pedido);
    }

    @Test
    void listarPedidosAplicaBusquedaEstadoYFecha() throws Exception {
        VentaWeb pedidoCoincidente = pedido(12);
        pedidoCoincidente.setFechaVentWeb(
                LocalDateTime.of(2026, 1, 3, 10, 0)
        );
        VentaWeb pedidoFueraDeFiltro = pedido(21);
        pedidoFueraDeFiltro.setEstadoVentWeb("Entregado");
        pedidoFueraDeFiltro.setFechaVentWeb(
                LocalDateTime.of(2026, 1, 3, 10, 0)
        );
        when(ventaWebRepository.findAllByOrderByFechaVentWebDesc())
                .thenReturn(List.of(pedidoCoincidente, pedidoFueraDeFiltro));

        mockMvc.perform(get("/ventas-web")
                        .param("busqueda", "#YUL-12")
                        .param("estado", "Pendiente")
                        .param("fecha", "2026-01-03"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "ventasWeb",
                        List.of(pedidoCoincidente)
                ))
                .andExpect(model().attribute(
                        "fechaFiltro",
                        LocalDate.of(2026, 1, 3)
                ));
    }

    @Test
    void actualizarEstadoGuardaSoloEstadosValidos() throws Exception {
        VentaWeb pedido = pedido(12);
        when(ventaWebRepository.findById(12))
                .thenReturn(Optional.of(pedido));

        mockMvc.perform(post("/ventas-web/12/estado")
                        .param("estadoVentWeb", "En preparación"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ventas-web"))
                .andExpect(flash().attributeExists("mensajePedido"));

        assertEquals("En preparación", pedido.getEstadoVentWeb());
        verify(ventaWebRepository).save(pedido);
    }

    @Test
    void actualizarEstadoRechazaValoresFueraDelCatalogo() throws Exception {
        mockMvc.perform(post("/ventas-web/12/estado")
                        .param("estadoVentWeb", "Pago aprobado"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ventas-web"))
                .andExpect(flash().attributeExists("errorPedido"));

        verify(ventaWebRepository, never()).findById(12);
        verify(ventaWebRepository, never()).save(
                org.mockito.ArgumentMatchers.any(VentaWeb.class)
        );
    }

    @Test
    void verPedidoCargaSusProductos() throws Exception {
        VentaWeb pedido = pedido(12);
        when(ventaWebRepository.findById(12))
                .thenReturn(Optional.of(pedido));
        when(detalleVentaWebRepository.findByVentaWebIdsWithProducto(
                List.of(12)))
                .thenReturn(List.of(new DetalleVentaWeb()));

        mockMvc.perform(get("/ventas-web/ver/12"))
                .andExpect(status().isOk())
                .andExpect(view().name("ventas-web/ver"))
                .andExpect(model().attributeExists("detalles"));

        verify(detalleVentaWebRepository)
                .findByVentaWebIdsWithProducto(List.of(12));
    }

    private VentaWeb pedido(Integer id) {
        VentaWeb pedido = new VentaWeb();
        pedido.setIdVentaWeb(id);
        pedido.setEstadoVentWeb("Pendiente");
        return pedido;
    }
}
