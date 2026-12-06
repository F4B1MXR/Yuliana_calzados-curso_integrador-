package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Caja;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.VentaFisica;
import com.example.avance_n2.repository.CajaRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CajaControllerTest {

    private static final Sort ORDEN = Sort.by(
            Sort.Order.desc("fechaAperturaCaja"),
            Sort.Order.desc("idCaja"));

    @Mock
    private CajaRepository cajaRepository;

    @Mock
    private TrabajadorRepository trabajadorRepository;

    @Mock
    private VentaFisicaRepository ventaFisicaRepository;

    private CajaController controller;
    private Trabajador vendedor;
    private SesionUsuario vendedorSesion;
    private SesionUsuario otroVendedorSesion;
    private SesionUsuario adminSesion;

    @BeforeEach
    void setUp() {
        controller = new CajaController(
                cajaRepository,
                trabajadorRepository,
                ventaFisicaRepository);

        vendedor = new Trabajador();
        vendedor.setIdTrabajador(8);

        vendedorSesion = new SesionUsuario(8, "brandon@yuliana.com", "Brandon", "Vendedor");
        otroVendedorSesion = new SesionUsuario(9, "rebeca@yuliana.com", "Rebeca", "Vendedor");
        adminSesion = new SesionUsuario(1, "admin@yuliana.com", "Admin", "Administrador");
    }

    @Test
    void administradorVeLasCajasDeTodosLosVendedores() {
        when(cajaRepository.findAll(ORDEN)).thenReturn(List.of());
        Model model = new ExtendedModelMap();

        assertEquals("cajas/lista", controller.listar(adminSesion, model));

        verify(cajaRepository).findAll(ORDEN);
        assertEquals(true, model.getAttribute("esAdmin"));
    }

    @Test
    void vendedorVeSoloSusCajas() {
        Caja propia = caja(3, Caja.EstadoCaja.Abierta);
        when(cajaRepository.findByVendedor_IdTrabajador(8, ORDEN))
                .thenReturn(List.of(propia));
        Model model = new ExtendedModelMap();

        assertEquals("cajas/lista", controller.listar(vendedorSesion, model));

        assertEquals(List.of(propia), model.getAttribute("cajas"));
        assertEquals(false, model.getAttribute("esAdmin"));
        verify(cajaRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void nuevoAsignaAutomaticamenteAlVendedorDeLaSesion() {
        when(trabajadorRepository.findById(8)).thenReturn(Optional.of(vendedor));
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.empty());
        Model model = new ExtendedModelMap();

        assertEquals("cajas/formulario",
                controller.nuevo(vendedorSesion, model, new RedirectAttributesModelMap()));

        Caja caja = (Caja) model.getAttribute("caja");
        assertEquals(vendedor, caja.getVendedor());
    }

    @Test
    void nuevoMuestraAvisoSiElVendedorYaTieneUnaCajaAbierta() {
        when(trabajadorRepository.findById(8)).thenReturn(Optional.of(vendedor));
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta))
                .thenReturn(Optional.of(caja(3, Caja.EstadoCaja.Abierta)));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        assertEquals("redirect:/cajas",
                controller.nuevo(vendedorSesion, new ExtendedModelMap(), redirect));
        assertEquals(CajaController.AVISO_CAJA_ABIERTA,
                redirect.getFlashAttributes().get("aviso"));
    }

    @Test
    void guardarNoPermiteAbrirOtraCajaSiYaHayUnaAbierta() {
        when(trabajadorRepository.findById(8)).thenReturn(Optional.of(vendedor));
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta))
                .thenReturn(Optional.of(caja(3, Caja.EstadoCaja.Abierta)));
        Caja nueva = new Caja();
        nueva.setMontoInicialCaja(new BigDecimal("50.00"));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        assertEquals("redirect:/cajas", controller.guardar(
                nueva,
                new BeanPropertyBindingResult(nueva, "caja"),
                vendedorSesion,
                new ExtendedModelMap(),
                redirect));

        verify(cajaRepository, never()).save(any());
        assertEquals(CajaController.AVISO_CAJA_ABIERTA,
                redirect.getFlashAttributes().get("aviso"));
    }

    @Test
    void guardarAbreLaCajaANombreDelVendedorDeLaSesion() {
        when(trabajadorRepository.findById(8)).thenReturn(Optional.of(vendedor));
        when(cajaRepository.findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                8, Caja.EstadoCaja.Abierta)).thenReturn(Optional.empty());
        Caja nueva = new Caja();
        nueva.setMontoInicialCaja(new BigDecimal("50.00"));

        assertEquals("redirect:/cajas", controller.guardar(
                nueva,
                new BeanPropertyBindingResult(nueva, "caja"),
                vendedorSesion,
                new ExtendedModelMap(),
                new RedirectAttributesModelMap()));

        ArgumentCaptor<Caja> captor = ArgumentCaptor.forClass(Caja.class);
        verify(cajaRepository).save(captor.capture());
        assertEquals(vendedor, captor.getValue().getVendedor());
        assertEquals(Caja.EstadoCaja.Abierta, captor.getValue().getEstadoCaja());
    }

    @Test
    void vendedorNoPuedeCerrarLaCajaDeOtroVendedor() {
        when(cajaRepository.findById(3))
                .thenReturn(Optional.of(caja(3, Caja.EstadoCaja.Abierta)));

        assertEquals("redirect:/cajas",
                controller.mostrarCerrar(3, otroVendedorSesion, new ExtendedModelMap()));
    }

    @Test
    void mostrarCerrarCalculaElMontoRegistradoConMontoInicialMasVentas() {
        LocalDateTime apertura = LocalDateTime.now().minusHours(8);
        Caja caja = caja(17, Caja.EstadoCaja.Abierta);
        caja.setFechaAperturaCaja(apertura);
        caja.setMontoInicialCaja(new BigDecimal("100.00"));

        when(cajaRepository.findById(17)).thenReturn(Optional.of(caja));
        when(
                ventaFisicaRepository
                        .findByCaja_IdCajaAndFechaVentFisGreaterThanEqualAndFechaVentFisLessThanAndEstadoPagoFis(
                                eq(17),
                                eq(apertura),
                                any(),
                                eq("Pagado")))
                .thenReturn(List.of(
                        venta("Efectivo", "524.70"),
                        venta("Tarjeta", "439.90"),
                        venta("Yape_Plin", "319.90"),
                        venta("Transferencia", "20.00"),
                        venta("Metodo legado", "5.00")));

        Model model = new ExtendedModelMap();

        assertEquals("cajas/cerrar", controller.mostrarCerrar(17, vendedorSesion, model));
        assertEquals(new BigDecimal("1309.50"), model.getAttribute("totalVentas"));
        assertEquals(new BigDecimal("1409.50"), model.getAttribute("montoRegistrado"));
        assertEquals(5, model.getAttribute("cantidadVentas"));
        assertEquals(new BigDecimal("524.70"), model.getAttribute("totalEfectivo"));
        assertEquals(new BigDecimal("439.90"), model.getAttribute("totalTarjeta"));
        assertEquals(new BigDecimal("319.90"), model.getAttribute("totalYapePlin"));
        assertEquals(new BigDecimal("20.00"), model.getAttribute("totalTransferencia"));
        assertEquals(new BigDecimal("5.00"), model.getAttribute("totalOtros"));
        assertTrue((Boolean) model.getAttribute("hayTransferencias"));
        assertTrue((Boolean) model.getAttribute("hayOtrosPagos"));
    }

    @Test
    void administradorCierraCajaConMontoAutomaticoYObservacion() {
        LocalDateTime apertura = LocalDateTime.now().minusHours(2);
        Caja caja = caja(5, Caja.EstadoCaja.Abierta);
        caja.setFechaAperturaCaja(apertura);
        caja.setMontoInicialCaja(new BigDecimal("45.00"));

        when(cajaRepository.findById(5)).thenReturn(Optional.of(caja));
        when(
                ventaFisicaRepository
                        .findByCaja_IdCajaAndFechaVentFisGreaterThanEqualAndFechaVentFisLessThanAndEstadoPagoFis(
                                eq(5), eq(apertura), any(), eq("Pagado")))
                .thenReturn(List.of(venta("Tarjeta", "64.90")));

        assertEquals("redirect:/cajas", controller.cerrar(
                5, "  Faltó cambio en monedas  ", adminSesion,
                new RedirectAttributesModelMap()));

        verify(cajaRepository).save(caja);
        assertEquals(Caja.EstadoCaja.Cerrada, caja.getEstadoCaja());
        assertEquals(new BigDecimal("109.90"), caja.getMontoFinalCaja());
        assertEquals("Faltó cambio en monedas", caja.getObservacionCaja());
    }

    @Test
    void cerrarSinObservacionGuardaNull() {
        Caja caja = caja(6, Caja.EstadoCaja.Abierta);
        caja.setFechaAperturaCaja(LocalDateTime.now().minusHours(1));
        caja.setMontoInicialCaja(new BigDecimal("10.00"));
        when(cajaRepository.findById(6)).thenReturn(Optional.of(caja));

        controller.cerrar(6, "   ", vendedorSesion, new RedirectAttributesModelMap());

        assertNull(caja.getObservacionCaja());
        assertEquals(new BigDecimal("10.00"), caja.getMontoFinalCaja());
    }

    @Test
    void eliminarNoBorraCajasConVentas() {
        when(cajaRepository.findById(3))
                .thenReturn(Optional.of(caja(3, Caja.EstadoCaja.Cerrada)));
        when(ventaFisicaRepository.existsByCaja_IdCaja(3)).thenReturn(true);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        assertEquals("redirect:/cajas", controller.eliminar(3, adminSesion, redirect));

        verify(cajaRepository, never()).delete(any());
        assertTrue(redirect.getFlashAttributes().containsKey("error"));
    }

    @Test
    void administradorPuedeEliminarCajaSinVentas() {
        Caja caja = caja(3, Caja.EstadoCaja.Cerrada);
        when(cajaRepository.findById(3)).thenReturn(Optional.of(caja));
        when(ventaFisicaRepository.existsByCaja_IdCaja(3)).thenReturn(false);

        controller.eliminar(3, adminSesion, new RedirectAttributesModelMap());

        verify(cajaRepository).delete(caja);
    }

    private Caja caja(int id, Caja.EstadoCaja estado) {
        Caja caja = new Caja();
        caja.setIdCaja(id);
        caja.setVendedor(vendedor);
        caja.setEstadoCaja(estado);
        return caja;
    }

    private VentaFisica venta(String metodoPago, String total) {
        VentaFisica venta = new VentaFisica();
        venta.setMetodoPagoFis(metodoPago);
        venta.setTotalVentFis(new BigDecimal(total));
        return venta;
    }
}
