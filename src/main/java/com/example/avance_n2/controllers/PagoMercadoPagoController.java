package com.example.avance_n2.controllers;

import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.services.MercadoPagoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Pago en línea de pedidos web con Mercado Pago
@Controller
@RequestMapping("/pagos/mercadopago")
public class PagoMercadoPagoController {

    private static final Logger log = LoggerFactory.getLogger(PagoMercadoPagoController.class);
    private static final String MIS_PEDIDOS = "redirect:/mi-perfil#mis-pedidos";

    private final VentaWebRepository ventaWebRepository;
    private final MercadoPagoService mercadoPagoService;

    public PagoMercadoPagoController(
            VentaWebRepository ventaWebRepository,
            MercadoPagoService mercadoPagoService) {
        this.ventaWebRepository = ventaWebRepository;
        this.mercadoPagoService = mercadoPagoService;
    }

    // Lleva al cliente a la página de pago de Mercado Pago
    @GetMapping("/{idVentaWeb}/pagar")
    public String pagar(
            @PathVariable Integer idVentaWeb,
            @SessionAttribute(name = "usuarioSesion", required = false) SesionUsuario usuario,
            RedirectAttributes redirectAttributes) {

        VentaWeb venta = pedidoDelCliente(idVentaWeb, usuario);
        if (venta == null || !mercadoPagoService.estaConfigurado()) {
            return MIS_PEDIDOS;
        }
        if ("Pagado".equals(venta.getEstadoPagoWeb())) {
            redirectAttributes.addFlashAttribute("mensajePago", "Este pedido ya está pagado.");
            return MIS_PEDIDOS;
        }

        try {
            return "redirect:" + mercadoPagoService.crearEnlaceDePago(venta);
        } catch (RestClientException | IllegalStateException ex) {
            log.warn("No se pudo crear el pago de YUL-{}", idVentaWeb, ex);
            redirectAttributes.addFlashAttribute(
                    "errorPago", "No se pudo conectar con Mercado Pago. Inténtalo nuevamente.");
            return MIS_PEDIDOS;
        }
    }

    // Mercado Pago regresa aquí después del pago (si hay URL pública configurada)
    @GetMapping("/retorno")
    public String retorno(
            @RequestParam(name = "external_reference", required = false) String referencia,
            @SessionAttribute(name = "usuarioSesion", required = false) SesionUsuario usuario,
            RedirectAttributes redirectAttributes) {

        Integer idVentaWeb = idDesdeReferencia(referencia);
        if (idVentaWeb == null) {
            return MIS_PEDIDOS;
        }
        return verificar(idVentaWeb, usuario, redirectAttributes);
    }

    // Consulta en Mercado Pago si el pedido ya se pagó y actualiza la BD
    @PostMapping("/{idVentaWeb}/verificar")
    public String verificar(
            @PathVariable Integer idVentaWeb,
            @SessionAttribute(name = "usuarioSesion", required = false) SesionUsuario usuario,
            RedirectAttributes redirectAttributes) {

        VentaWeb venta = pedidoDelCliente(idVentaWeb, usuario);
        if (venta == null || !mercadoPagoService.estaConfigurado()) {
            return MIS_PEDIDOS;
        }

        if ("Pagado".equals(venta.getEstadoPagoWeb())) {
            redirectAttributes.addFlashAttribute("mensajePago", "Este pedido ya está pagado.");
        } else if (mercadoPagoService.tienePagoAprobado(venta)) {
            MercadoPagoService.marcarComoPagado(venta);
            ventaWebRepository.save(venta);
            redirectAttributes.addFlashAttribute(
                    "mensajePago",
                    "¡Pago aprobado! El pedido " + MercadoPagoService.referenciaDe(venta)
                            + " quedó registrado como pagado.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "errorPago",
                    "Aún no vemos un pago aprobado para "
                            + MercadoPagoService.referenciaDe(venta)
                            + ". Si ya pagaste, espera unos segundos y vuelve a verificar.");
        }
        return MIS_PEDIDOS;
    }

    private VentaWeb pedidoDelCliente(Integer idVentaWeb, SesionUsuario usuario) {
        if (usuario == null || usuario.getIdUsuario() == null) {
            return null;
        }
        return ventaWebRepository.findById(idVentaWeb)
                .filter(venta -> venta.getCarrito() != null
                        && venta.getCarrito().getUsuario() != null
                        && usuario.getIdUsuario().equals(
                                venta.getCarrito().getUsuario().getIdUsuario()))
                .orElse(null);
    }

    private Integer idDesdeReferencia(String referencia) {
        if (referencia == null || !referencia.startsWith("YUL-")) {
            return null;
        }
        try {
            return Integer.valueOf(referencia.substring(4));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
