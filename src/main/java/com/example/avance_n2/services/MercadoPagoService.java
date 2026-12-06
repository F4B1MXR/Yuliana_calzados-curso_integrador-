package com.example.avance_n2.services;

import com.example.avance_n2.models.VentaWeb;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Conexión con Mercado Pago (Checkout Pro) usando su API REST
@Service
public class MercadoPagoService {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoService.class);
    private static final String API = "https://api.mercadopago.com";

    private final String accessToken;
    private final String urlPublica;
    private final RestClient restClient;

    @org.springframework.beans.factory.annotation.Autowired
    public MercadoPagoService(
            @Value("${mercadopago.access-token:}") String accessToken,
            @Value("${app.url-publica:}") String urlPublica) {
        this(accessToken, urlPublica, RestClient.builder());
    }

    MercadoPagoService(
            String accessToken,
            String urlPublica,
            RestClient.Builder restClientBuilder) {
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        this.urlPublica = urlPublica == null ? "" : urlPublica.trim().replaceAll("/+$", "");
        this.restClient = restClientBuilder.baseUrl(API).build();
    }

    // Solo se ofrece el pago en línea si hay un Access Token configurado
    public boolean estaConfigurado() {
        return !accessToken.isEmpty();
    }

    public static String referenciaDe(VentaWeb venta) {
        return "YUL-" + venta.getIdVentaWeb();
    }

    // Crea la preferencia de pago y devuelve el enlace para pagar
    public String crearEnlaceDePago(VentaWeb venta) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", referenciaDe(venta));
        item.put("title", "Pedido " + referenciaDe(venta) + " - Yuliana Calzados");
        item.put("quantity", 1);
        item.put("currency_id", "PEN");
        item.put("unit_price", venta.getTotalVentWeb().setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> preferencia = new LinkedHashMap<>();
        preferencia.put("items", List.of(item));
        preferencia.put("external_reference", referenciaDe(venta));
        preferencia.put("statement_descriptor", "YULIANA CALZADOS");

        // Mercado Pago no acepta "localhost" como URL de retorno.
        // Si hay una URL pública (por ejemplo de ngrok), se usa para volver a la tienda.
        if (!urlPublica.isEmpty()) {
            String retorno = urlPublica + "/pagos/mercadopago/retorno";
            preferencia.put("back_urls", Map.of(
                    "success", retorno,
                    "pending", retorno,
                    "failure", retorno));
            preferencia.put("auto_return", "approved");
        }

        Map<?, ?> respuesta = restClient.post()
                .uri("/checkout/preferences")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(preferencia)
                .retrieve()
                .body(Map.class);

        Object enlace = respuesta == null ? null : respuesta.get("init_point");
        if (enlace == null) {
            throw new IllegalStateException("Mercado Pago no devolvió el enlace de pago");
        }
        return enlace.toString();
    }

    // Busca en Mercado Pago si el pedido tiene un pago aprobado
    // Deja el pedido como pagado; si aún estaba "Pendiente", pasa a "En preparación"
    public static void marcarComoPagado(VentaWeb venta) {
        venta.setEstadoPagoWeb("Pagado");
        if ("Pendiente".equals(venta.getEstadoVentWeb())) {
            venta.setEstadoVentWeb("En preparación");
        }
    }

    public boolean tienePagoAprobado(VentaWeb venta) {
        try {
            Map<?, ?> respuesta = restClient.get()
                    .uri(uri -> uri.path("/v1/payments/search")
                            .queryParam("external_reference", referenciaDe(venta))
                            .queryParam("sort", "date_created")
                            .queryParam("criteria", "desc")
                            .build())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);

            Object resultados = respuesta == null ? null : respuesta.get("results");
            if (!(resultados instanceof List<?> pagos)) {
                return false;
            }

            log.info("Mercado Pago: {} pago(s) encontrados para {}: {}",
                    pagos.size(), referenciaDe(venta),
                    pagos.stream()
                            .filter(Map.class::isInstance)
                            .map(Map.class::cast)
                            .map(pago -> pago.get("status") + " S/ " + pago.get("transaction_amount"))
                            .toList());

            return pagos.stream()
                    .filter(Map.class::isInstance)
                    .map(Map.class::cast)
                    .anyMatch(pago -> "approved".equals(pago.get("status"))
                            && referenciaDe(venta).equals(pago.get("external_reference"))
                            && montoCoincide(pago.get("transaction_amount"), venta));
        } catch (RestClientException ex) {
            log.warn("No se pudo consultar el pago de {} en Mercado Pago", referenciaDe(venta), ex);
            return false;
        }
    }

    private boolean montoCoincide(Object monto, VentaWeb venta) {
        return Optional.ofNullable(monto)
                .map(valor -> new BigDecimal(valor.toString()))
                .map(valor -> valor.compareTo(venta.getTotalVentWeb()) == 0)
                .orElse(false);
    }
}
