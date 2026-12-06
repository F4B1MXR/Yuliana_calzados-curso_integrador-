package com.example.avance_n2.services;

import com.example.avance_n2.models.VentaWeb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MercadoPagoServiceTest {

    private MockRestServiceServer servidor;
    private MercadoPagoService servicio;
    private VentaWeb venta;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        servicio = new MercadoPagoService("TEST-token", "", builder);

        venta = new VentaWeb();
        venta.setIdVentaWeb(12);
        venta.setTotalVentWeb(new BigDecimal("112.00"));
    }

    @Test
    void sinTokenNoEstaConfigurado() {
        assertFalse(new MercadoPagoService("", "", RestClient.builder()).estaConfigurado());
        assertTrue(servicio.estaConfigurado());
    }

    @Test
    void creaLaPreferenciaConElTotalYLaReferenciaDelPedido() {
        servidor.expect(requestTo("https://api.mercadopago.com/checkout/preferences"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer TEST-token"))
                .andExpect(jsonPath("$.external_reference").value("YUL-12"))
                .andExpect(jsonPath("$.items[0].unit_price").value(112.00))
                .andExpect(jsonPath("$.items[0].currency_id").value("PEN"))
                .andRespond(withSuccess(
                        "{\"init_point\":\"https://www.mercadopago.com.pe/checkout/v1/redirect?pref_id=1\"}",
                        MediaType.APPLICATION_JSON));

        assertEquals(
                "https://www.mercadopago.com.pe/checkout/v1/redirect?pref_id=1",
                servicio.crearEnlaceDePago(venta));
        servidor.verify();
    }

    @Test
    void agregaLaUrlDeRetornoDeLaTiendaSinRetornoAutomaticoEnLocalhost() {
        servidor.expect(requestTo("https://api.mercadopago.com/checkout/preferences"))
                .andExpect(jsonPath("$.back_urls.success")
                        .value("http://localhost:8080/pagos/mercadopago/retorno"))
                .andExpect(jsonPath("$.auto_return").doesNotExist())
                .andRespond(withSuccess(
                        "{\"init_point\":\"https://mp/pagar\"}",
                        MediaType.APPLICATION_JSON));

        assertEquals("https://mp/pagar",
                servicio.crearEnlaceDePago(venta, "http://localhost:8080/"));
        servidor.verify();
    }

    @Test
    void detectaUnPagoAprobadoPorElMontoCorrecto() {
        servidor.expect(requestTo(org.hamcrest.Matchers.startsWith(
                        "https://api.mercadopago.com/v1/payments/search?external_reference=YUL-12")))
                .andRespond(withSuccess(
                        "{\"results\":[{\"status\":\"approved\",\"external_reference\":\"YUL-12\",\"transaction_amount\":112.0}]}",
                        MediaType.APPLICATION_JSON));

        assertTrue(servicio.tienePagoAprobado(venta));
    }

    @Test
    void ignoraPagosRechazadosODeOtroMonto() {
        servidor.expect(requestTo(org.hamcrest.Matchers.startsWith(
                        "https://api.mercadopago.com/v1/payments/search")))
                .andRespond(withSuccess(
                        "{\"results\":[{\"status\":\"rejected\",\"external_reference\":\"YUL-12\",\"transaction_amount\":112.0},"
                                + "{\"status\":\"approved\",\"external_reference\":\"YUL-12\",\"transaction_amount\":1.0}]}",
                        MediaType.APPLICATION_JSON));

        assertFalse(servicio.tienePagoAprobado(venta));
    }
}
