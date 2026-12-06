package com.example.avance_n2.controllers;

import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import com.example.avance_n2.models.Caja;
import com.example.avance_n2.models.DetalleVentaFisica;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.VentaFisica;
import com.example.avance_n2.repository.CajaRepository;
import com.example.avance_n2.repository.DetalleVentaFisicaRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VentaFisicaControllerTest {

    @Mock
    private VentaFisicaRepository ventaFisicaRepository;

    @Mock
    private DetalleVentaFisicaRepository detalleRepository;

    @Mock
    private CajaRepository cajaRepository;

    @Mock
    private ProductoVariacionRepository variacionRepository;

    private VentaFisicaController controller;
    private Caja caja;
    private SesionUsuario vendedorSesion;
    private ProductoVariacion primeraVariacion;
    private ProductoVariacion segundaVariacion;

    @BeforeEach
    void setUp() {
        controller = new VentaFisicaController(
                ventaFisicaRepository,
                detalleRepository,
                cajaRepository,
                variacionRepository);

        Trabajador vendedor = new Trabajador();
        vendedor.setIdTrabajador(8);

        caja = new Caja();
        caja.setIdCaja(4);
        caja.setVendedor(vendedor);
        caja.setEstadoCaja(Caja.EstadoCaja.Abierta);

        vendedorSesion = new SesionUsuario(8, "vendedor@yuliana.com", "Vendedor", "Vendedor");

        primeraVariacion = variacion(11, "Modelo A", "37", 5, "100.00");
        segundaVariacion = variacion(12, "Modelo B", "38", 6, "25.00");
    }

    @Test
    void listarOrdenaLasVentasPorFechaMasReciente() {
        Sort orden = Sort.by(
                Sort.Order.desc("fechaVentFis"),
                Sort.Order.desc("idVentaFisica"));
        when(ventaFisicaRepository.findAll(orden)).thenReturn(List.of());

        assertEquals(
                "ventas-fisicas/lista",
                controller.listar(new ExtendedModelMap()));

        verify(ventaFisicaRepository).findAll(orden);
    }

    @Test
    void guardarRegistraVariosProductosYActualizaTotalYStock() {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.of(caja));
        when(variacionRepository.findById(11))
                .thenReturn(Optional.of(primeraVariacion));
        when(variacionRepository.findById(12))
                .thenReturn(Optional.of(segundaVariacion));

        String resultado = controller.guardar(
                List.of(11, 12),
                List.of(1, 2),
                "Tarjeta",
                null,
                vendedorSesion,
                new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertEquals("redirect:/ventas-fisicas", resultado);

        ArgumentCaptor<VentaFisica> ventaCaptor =
                ArgumentCaptor.forClass(VentaFisica.class);
        verify(ventaFisicaRepository).save(ventaCaptor.capture());
        assertEquals(new BigDecimal("150.00"),
                ventaCaptor.getValue().getTotalVentFis());

        ArgumentCaptor<DetalleVentaFisica> detalleCaptor =
                ArgumentCaptor.forClass(DetalleVentaFisica.class);
        verify(detalleRepository, times(2)).save(detalleCaptor.capture());
        assertEquals(List.of(11, 12), detalleCaptor.getAllValues().stream()
                .map(detalle -> detalle.getVariacion().getIdVariacion())
                .toList());
        assertEquals(4, primeraVariacion.getStock());
        assertEquals(4, segundaVariacion.getStock());
    }

    @Test
    void guardarAceptaListasDeProductosEnElFormulario() throws Exception {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.of(caja));
        when(variacionRepository.findById(11))
                .thenReturn(Optional.of(primeraVariacion));
        when(variacionRepository.findById(12))
                .thenReturn(Optional.of(segundaVariacion));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        mockMvc.perform(post("/ventas-fisicas/guardar")
                        .sessionAttr("usuarioSesion", vendedorSesion)
                        .param("idVariaciones", "11", "12")
                        .param("cantidades", "1", "2")
                        .param("metodoPagoFis", "Tarjeta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/ventas-fisicas"));

        verify(detalleRepository, times(2)).save(any());
    }

    @Test
    void guardarAgrupaDuplicadosAntesDeValidarStock() {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.of(caja));
        when(variacionRepository.findById(11))
                .thenReturn(Optional.of(primeraVariacion));
        when(variacionRepository
                .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                        Producto.EstadoProducto.Activo, 0))
                .thenReturn(List.of(primeraVariacion));

        Model model = new ExtendedModelMap();
        String resultado = controller.guardar(
                List.of(11, 11),
                List.of(3, 3),
                "Tarjeta",
                null,
                vendedorSesion,
                model,
                new RedirectAttributesModelMap());

        assertEquals("ventas-fisicas/formulario", resultado);
        assertEquals(
                "Stock insuficiente para Modelo A, talla 37. Unidades disponibles: 5",
                model.getAttribute("error"));
        verify(ventaFisicaRepository, never()).save(any());
        verify(detalleRepository, never()).save(any());
    }

    @Test
    void guardarRechazaEfectivoMenorAlTotal() {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.of(caja));
        when(variacionRepository.findById(11))
                .thenReturn(Optional.of(primeraVariacion));
        when(variacionRepository
                .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                        Producto.EstadoProducto.Activo, 0))
                .thenReturn(List.of(primeraVariacion));

        Model model = new ExtendedModelMap();
        String resultado = controller.guardar(
                List.of(11),
                List.of(1),
                "Efectivo",
                new BigDecimal("99.99"),
                vendedorSesion,
                model,
                new RedirectAttributesModelMap());

        assertEquals("ventas-fisicas/formulario", resultado);
        assertEquals(
                "El monto recibido debe ser igual o mayor al total.",
                model.getAttribute("error"));
        verify(ventaFisicaRepository, never()).save(any());
    }

    @Test
    void nuevoMuestraSoloLaCajaAbiertaDelVendedorDeLaSesion() {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.of(caja));
        when(variacionRepository
                .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                        Producto.EstadoProducto.Activo, 0))
                .thenReturn(List.of());

        Model model = new ExtendedModelMap();

        assertEquals("ventas-fisicas/formulario",
                controller.nuevo(vendedorSesion, model));
        assertEquals(caja, model.getAttribute("cajaAbierta"));
    }

    @Test
    void guardarRechazaVentaSiElVendedorNoTieneCajaAbierta() {
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.empty());
        when(variacionRepository
                .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                        Producto.EstadoProducto.Activo, 0))
                .thenReturn(List.of(primeraVariacion));

        Model model = new ExtendedModelMap();
        String resultado = controller.guardar(
                List.of(11),
                List.of(1),
                "Tarjeta",
                null,
                vendedorSesion,
                model,
                new RedirectAttributesModelMap());

        assertEquals("ventas-fisicas/formulario", resultado);
        assertEquals(
                "No tienes una caja abierta. Abre una caja antes de vender.",
                model.getAttribute("error"));
        verify(ventaFisicaRepository, never()).save(any());
    }

    private ProductoVariacion variacion(
            int id,
            String modelo,
            String talla,
            int stock,
            String precio) {
        Producto producto = new Producto();
        producto.setIdProducto(id);
        producto.setModeloProd(modelo);
        producto.setEstadoProd(Producto.EstadoProducto.Activo);
        producto.setPrecioProd(new BigDecimal(precio));

        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setIdVariacion(id);
        variacion.setProducto(producto);
        variacion.setTalla(talla);
        variacion.setColorPv("Negro");
        variacion.setStock(stock);
        return variacion;
    }
}
