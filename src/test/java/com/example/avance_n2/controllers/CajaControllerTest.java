package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Caja;
import com.example.avance_n2.models.VentaFisica;
import com.example.avance_n2.repository.CajaRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CajaControllerTest {

    @Mock
    private CajaRepository cajaRepository;

    @Mock
    private TrabajadorRepository trabajadorRepository;

    @Mock
    private VentaFisicaRepository ventaFisicaRepository;

    private CajaController controller;

    @BeforeEach
    void setUp() {
        controller = new CajaController(
                cajaRepository,
                trabajadorRepository,
                ventaFisicaRepository);
    }

    @Test
    void listarOrdenaLasCajasPorAperturaMasReciente() {
        Sort orden = Sort.by(
                Sort.Order.desc("fechaAperturaCaja"),
                Sort.Order.desc("idCaja"));
        when(cajaRepository.findAll(orden)).thenReturn(List.of());

        assertEquals(
                "cajas/lista",
                controller.listar(new ExtendedModelMap()));

        verify(cajaRepository).findAll(orden);
    }

    @Test
    void mostrarCerrarResumeVentasPorMetodoDePagoDeLaCaja() {
        LocalDateTime apertura = LocalDateTime.now().minusHours(8);
        Caja caja = new Caja();
        caja.setIdCaja(17);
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

        assertEquals("cajas/cerrar", controller.mostrarCerrar(17, model));
        assertEquals(new BigDecimal("1309.50"), model.getAttribute("totalVentas"));
        assertEquals(5, model.getAttribute("cantidadVentas"));
        assertEquals(new BigDecimal("524.70"), model.getAttribute("totalEfectivo"));
        assertEquals(new BigDecimal("439.90"), model.getAttribute("totalTarjeta"));
        assertEquals(new BigDecimal("319.90"), model.getAttribute("totalYapePlin"));
        assertEquals(new BigDecimal("20.00"), model.getAttribute("totalTransferencia"));
        assertEquals(new BigDecimal("5.00"), model.getAttribute("totalOtros"));
        assertTrue((Boolean) model.getAttribute("hayTransferencias"));
        assertTrue((Boolean) model.getAttribute("hayOtrosPagos"));

        verify(ventaFisicaRepository)
                .findByCaja_IdCajaAndFechaVentFisGreaterThanEqualAndFechaVentFisLessThanAndEstadoPagoFis(
                        eq(17),
                        eq(apertura),
                        any(),
                        eq("Pagado"));
    }

    private VentaFisica venta(String metodoPago, String total) {
        VentaFisica venta = new VentaFisica();
        venta.setMetodoPagoFis(metodoPago);
        venta.setTotalVentFis(new BigDecimal(total));
        return venta;
    }
}
