package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Carrito;
import com.example.avance_n2.models.DetalleCarrito;
import com.example.avance_n2.models.DetalleVentaWeb;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.VentaWeb;

import com.example.avance_n2.repository.CarritoRepository;
import com.example.avance_n2.repository.DetalleVentaWebRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.repository.ZonaEnvioRepository;
import com.example.avance_n2.services.MercadoPagoService;
import com.example.avance_n2.models.ZonaEnvio;

import jakarta.transaction.Transactional;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pedidos web: creación desde el checkout y gestión de estados por el administrador.
 */
@Controller
@RequestMapping("/ventas-web")
public class VentaWebController {

    private static final List<String> ESTADOS_PEDIDO = List.of(
            "Pendiente",
            "En preparación",
            "Enviado",
            "Entregado",
            "Cancelado",
            "Anulado"
    );

    private final VentaWebRepository ventaWebRepository;
    private final CarritoRepository carritoRepository;
    private final ProductoVariacionRepository variacionRepository;
    private final DetalleVentaWebRepository detalleRepository;
    private final ZonaEnvioRepository zonaEnvioRepository;
    private final MercadoPagoService mercadoPagoService;

    static final String DIRECCION_RECOJO = "Recojo en tienda - Sede ";
    static final java.util.Set<String> SEDES_RECOJO = java.util.Set.of("Trujillo", "Lima");

    public VentaWebController(
            VentaWebRepository ventaWebRepository,
            CarritoRepository carritoRepository,
            ProductoVariacionRepository variacionRepository,
            DetalleVentaWebRepository detalleRepository,
            ZonaEnvioRepository zonaEnvioRepository,
            MercadoPagoService mercadoPagoService) {

        this.ventaWebRepository = ventaWebRepository;
        this.carritoRepository = carritoRepository;
        this.variacionRepository = variacionRepository;
        this.detalleRepository = detalleRepository;
        this.zonaEnvioRepository = zonaEnvioRepository;
        this.mercadoPagoService = mercadoPagoService;
    }

    // Listar las ventas web
    @GetMapping
    public String listar(
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model model) {
        String termino = busqueda == null
                ? ""
                : busqueda.trim().toLowerCase(Locale.ROOT);

        List<VentaWeb> todas = ventaWebRepository.findAllByOrderByFechaVentWebDesc();
        // Antes de mostrar la lista, revisa en Mercado Pago los pedidos aún sin pagar
        sincronizarPagosPendientes(todas);

        List<VentaWeb> ventas = todas
                .stream()
                .filter(venta -> estado == null || estado.isBlank()
                        || estado.equals(venta.getEstadoVentWeb()))
                .filter(venta -> fecha == null
                        || (venta.getFechaVentWeb() != null
                        && fecha.equals(venta.getFechaVentWeb().toLocalDate())))
                .filter(venta -> coincideBusqueda(venta, termino))
                .toList();

        model.addAttribute(
                "ventasWeb",
                ventas
        );
        model.addAttribute("estadosPedido", ESTADOS_PEDIDO);
        model.addAttribute("busqueda", busqueda == null ? "" : busqueda);
        model.addAttribute("estadoFiltro", estado == null ? "" : estado);
        model.addAttribute("fechaFiltro", fecha);
        return "ventas-web/lista";
    }

    // Si un pedido pagado con Mercado Pago ya tiene el pago aprobado,
    // lo marca como "Pagado" y pasa el pedido a "En preparación"
    private void sincronizarPagosPendientes(List<VentaWeb> ventas) {
        if (!mercadoPagoService.estaConfigurado()) {
            return;
        }
        for (VentaWeb venta : ventas) {
            if ("MercadoPago".equals(venta.getMetodoPagoWeb())
                    && !"Pagado".equals(venta.getEstadoPagoWeb())
                    && mercadoPagoService.tienePagoAprobado(venta)) {
                MercadoPagoService.marcarComoPagado(venta);
                ventaWebRepository.save(venta);
            }
        }
    }

    private boolean coincideBusqueda(VentaWeb venta, String termino) {
        if (termino.isEmpty()) {
            return true;
        }

        String terminoPedido = termino.replace("#yul-", "")
                .replace("#", "")
                .trim();
        if (venta.getIdVentaWeb() != null
                && venta.getIdVentaWeb().toString().contains(terminoPedido)) {
            return true;
        }

        if (venta.getCarrito() == null
                || venta.getCarrito().getUsuario() == null) {
            return false;
        }

        var usuario = venta.getCarrito().getUsuario();
        var cliente = usuario.getCliente();
        String nombreCliente = cliente == null
                ? ""
                : (cliente.getNombreCli() + " "
                + (cliente.getApellidoCli() == null
                ? ""
                : cliente.getApellidoCli())).toLowerCase(Locale.ROOT);
        String correo = usuario.getCorreoUsu() == null
                ? ""
                : usuario.getCorreoUsu().toLowerCase(Locale.ROOT);

        return nombreCliente.contains(termino) || correo.contains(termino);
    }

    // Formulario informativo de nueva venta
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("ventaWeb", new VentaWeb());
        return "ventas-web/formulario";
    }

    // Procesar una compra enviada desde el checkout
    @PostMapping("/comprar/{idUsuario}")
    @ResponseBody
    @Transactional
    public Map<String, Object> comprar(
            @PathVariable Integer idUsuario,
            HttpSession session,
            @RequestBody SolicitudCompra solicitud) {

        SesionUsuario usuarioSesion =
                (SesionUsuario) session.getAttribute("usuarioSesion");
        if (usuarioSesion != null
                && !usuarioSesion.getIdUsuario().equals(idUsuario)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes finalizar la compra con el carrito de otro usuario."
            );
        }

        // Tipo de entrega: recojo en tienda (gratis) o delivery por distrito
        boolean recojo = "Recojo".equals(solicitud.getTipoEntrega());
        ZonaEnvio zona = null;
        String direccion;

        if (recojo) {
            if (!SEDES_RECOJO.contains(solicitud.getSedeRecojo())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selecciona la sede de recojo: Trujillo o Lima."
                );
            }
            direccion = DIRECCION_RECOJO + solicitud.getSedeRecojo();
        } else {
            if (solicitud.getIdZona() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selecciona el distrito de entrega."
                );
            }

            zona = zonaEnvioRepository.findById(solicitud.getIdZona())
                    .filter(ZonaEnvio::isActivo)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "No hacemos delivery al distrito seleccionado."
                    ));

            if (solicitud.getDireccion() == null
                    || solicitud.getDireccion().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Debes ingresar una dirección de envío."
                );
            }

            direccion = solicitud.getDireccion().trim()
                    + ", " + zona.getDistrito()
                    + ", " + zona.getCiudad();
        }

        if (!recojo
                && solicitud.getReferencia() != null
                && !solicitud.getReferencia().isBlank()) {
            direccion += " (Referencia: "
                    + solicitud.getReferencia().trim() + ")";
        }

        // Si recibe otra persona, se guarda quién recibe junto a la dirección
        if (solicitud.isOtroDestinatario()) {
            String nombreDestinatario = solicitud.getNombreDestinatario() == null
                    ? "" : solicitud.getNombreDestinatario().trim();
            String telefonoDestinatario = solicitud.getTelefonoDestinatario() == null
                    ? "" : solicitud.getTelefonoDestinatario().trim();

            if (nombreDestinatario.isEmpty() || telefonoDestinatario.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ingresa el nombre y teléfono de quien recibe el pedido."
                );
            }

            direccion += " - Recibe: " + nombreDestinatario
                    + ", tel. " + telefonoDestinatario;
        }

        if (direccion.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La dirección completa no puede superar los 255 caracteres."
            );
        }

        // Convertir el método de pago al valor aceptado por MySQL
        String metodoPago;

        switch (solicitud.getMetodoPago() == null
                ? ""
                : solicitud.getMetodoPago()) {

            // La tienda cobra solo con Mercado Pago (ahí el cliente elige
            // tarjeta, Yape, banca por internet o PagoEfectivo)
            case "Mercado Pago":
                if (!mercadoPagoService.estaConfigurado()) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "El pago en línea no está disponible en este momento."
                    );
                }
                metodoPago = "MercadoPago";
                break;

            default:
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selecciona un método de pago válido."
                );
        }

        // Buscar el carrito activo del usuario
        Carrito carrito = carritoRepository
                .findByUsuario_IdUsuarioAndEstadoCarrito(
                        idUsuario,
                        Carrito.EstadoCarrito.Activo
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "No tienes un carrito activo."
                ));

        List<DetalleCarrito> productos = carrito.getDetalles();

        if (productos == null || productos.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tu carrito está vacío."
            );
        }

        // Preparar los detalles y calcular el subtotal
        List<DetalleVentaWeb> detallesVenta = new ArrayList<>();
        BigDecimal subtotalGeneral = BigDecimal.ZERO;

        for (DetalleCarrito detalleCarrito : productos) {

            if (detalleCarrito.getCantidad() == null
                    || detalleCarrito.getCantidad() < 1) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Hay una cantidad inválida en el carrito."
                );
            }

            ProductoVariacion variacion = detalleCarrito.getVariacion();
            String modelo = variacion.getProducto().getModeloProd();
            String talla = variacion.getTalla();

            // Verificar que haya stock suficiente
            if (variacion.getStock() < detalleCarrito.getCantidad()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para "
                                + modelo
                                + ", talla " + talla
                                + ". Disponible: " + variacion.getStock()
                );
            }

            // El precio se obtiene desde MySQL
            BigDecimal precio =
                    variacion.getProducto().getPrecioVenta();

            BigDecimal subtotal = precio.multiply(
                    BigDecimal.valueOf(detalleCarrito.getCantidad())
            );

            DetalleVentaWeb detalleVenta = new DetalleVentaWeb();
            detalleVenta.setVariacion(variacion);
            detalleVenta.setCantidad(detalleCarrito.getCantidad());
            detalleVenta.setPrecioUnitario(precio);
            detalleVenta.setSubtotal(subtotal);

            detallesVenta.add(detalleVenta);
            subtotalGeneral = subtotalGeneral.add(subtotal);
        }

        // El precio del envío se toma del distrito guardado en la BD
        BigDecimal costoEnvio = zona == null
                ? BigDecimal.ZERO
                : zona.getPrecioEnvio();
        BigDecimal total = subtotalGeneral.add(costoEnvio);

        // Crear la venta web
        VentaWeb venta = new VentaWeb();
        venta.setCarrito(carrito);
        venta.setFechaVentWeb(LocalDateTime.now());
        venta.setDireccionEnvioWeb(direccion);
        venta.setMetodoPagoWeb(metodoPago);
        venta.setEstadoPagoWeb("Pendiente");
        venta.setEstadoVentWeb("Pendiente");
        venta.setTipoEntregaWeb(recojo ? "Recojo" : "Delivery");
        venta.setZonaEnvio(zona);
        venta.setCostoEnvioWeb(costoEnvio);
        venta.setTotalVentWeb(total);

        ventaWebRepository.save(venta);
        com.example.avance_n2.monitoreo.MetricasNegocio.contar(
            com.example.avance_n2.monitoreo.MetricasNegocio.PEDIDOS_WEB);

        // Guardar cada producto comprado
        for (DetalleVentaWeb detalle : detallesVenta) {

            detalle.setVentaWeb(venta);
            detalleRepository.save(detalle);

            // Descontar stock de la variación correspondiente
            ProductoVariacion variacion = detalle.getVariacion();

            variacion.setStock(
                    variacion.getStock() - detalle.getCantidad()
            );

            variacionRepository.save(variacion);
        }

        // Marcar el carrito como finalizado
        carrito.setEstadoCarrito(Carrito.EstadoCarrito.Finalizado);
        carritoRepository.save(carrito);

        // Devolver el número real de venta al navegador
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje", "Compra registrada correctamente.");
        respuesta.put("idVentaWeb", venta.getIdVentaWeb());
        respuesta.put("subtotal", subtotalGeneral);
        respuesta.put("costoEnvio", costoEnvio);
        respuesta.put("total", total);

        // Con Mercado Pago, el navegador va a pagar después de registrar el pedido
        if ("MercadoPago".equals(metodoPago)) {
            respuesta.put(
                    "urlPago",
                    "/pagos/mercadopago/" + venta.getIdVentaWeb() + "/pagar"
            );
        }

        return respuesta;
    }

    // Consultar una venta web
    @GetMapping("/ver/{id}")
    public String ver(@PathVariable Integer id, Model model) {
        VentaWeb venta = ventaWebRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pedido no encontrado."
                ));
        sincronizarPagosPendientes(List.of(venta));

        model.addAttribute("ventaWeb", venta);
        model.addAttribute(
                "detalles",
                detalleRepository.findByVentaWebIdsWithProducto(List.of(id))
        );
        model.addAttribute("estadosPedido", ESTADOS_PEDIDO);
        return "ventas-web/ver";
    }

    @PostMapping("/{id}/estado")
    @Transactional
    public String actualizarEstadoDesdeLista(
            @PathVariable Integer id,
            @RequestParam String estadoVentWeb,
            RedirectAttributes redirectAttributes) {
        actualizarEstado(id, estadoVentWeb, redirectAttributes);
        return "redirect:/ventas-web";
    }

    @PostMapping("/ver/{id}/estado")
    @Transactional
    public String actualizarEstadoDesdeDetalle(
            @PathVariable Integer id,
            @RequestParam String estadoVentWeb,
            RedirectAttributes redirectAttributes) {
        actualizarEstado(id, estadoVentWeb, redirectAttributes);
        return "redirect:/ventas-web/ver/" + id;
    }

    private void actualizarEstado(
            Integer id,
            String estadoVentWeb,
            RedirectAttributes redirectAttributes) {
        if (!ESTADOS_PEDIDO.contains(estadoVentWeb)) {
            redirectAttributes.addFlashAttribute(
                    "errorPedido",
                    "Selecciona un estado válido para el pedido."
            );
            return;
        }

        VentaWeb venta = ventaWebRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pedido no encontrado."
                ));
        venta.setEstadoVentWeb(estadoVentWeb);
        ventaWebRepository.save(venta);
        redirectAttributes.addFlashAttribute(
                "mensajePedido",
                "El estado del pedido se actualizó correctamente."
        );
    }

    // Datos que recibimos desde el checkout
    public static class SolicitudCompra {

        private String direccion;
        private String departamento;
        private String referencia;
        private String metodoPago;
        // "Delivery" o "Recojo" y el distrito elegido
        private String tipoEntrega;
        private Integer idZona;
        // Sede elegida para el recojo en tienda: "Trujillo" o "Lima"
        private String sedeRecojo;

        public String getSedeRecojo() {
            return sedeRecojo;
        }

        public void setSedeRecojo(String sedeRecojo) {
            this.sedeRecojo = sedeRecojo;
        }
        // Datos de quien recibe cuando el pedido es para otra persona
        private boolean otroDestinatario;

        public String getTipoEntrega() {
            return tipoEntrega;
        }

        public void setTipoEntrega(String tipoEntrega) {
            this.tipoEntrega = tipoEntrega;
        }

        public Integer getIdZona() {
            return idZona;
        }

        public void setIdZona(Integer idZona) {
            this.idZona = idZona;
        }
        private String nombreDestinatario;
        private String telefonoDestinatario;

        public boolean isOtroDestinatario() {
            return otroDestinatario;
        }

        public void setOtroDestinatario(boolean otroDestinatario) {
            this.otroDestinatario = otroDestinatario;
        }

        public String getNombreDestinatario() {
            return nombreDestinatario;
        }

        public void setNombreDestinatario(String nombreDestinatario) {
            this.nombreDestinatario = nombreDestinatario;
        }

        public String getTelefonoDestinatario() {
            return telefonoDestinatario;
        }

        public void setTelefonoDestinatario(String telefonoDestinatario) {
            this.telefonoDestinatario = telefonoDestinatario;
        }

        public String getDireccion() {
            return direccion;
        }

        public void setDireccion(String direccion) {
            this.direccion = direccion;
        }

        public String getDepartamento() {
            return departamento;
        }

        public void setDepartamento(String departamento) {
            this.departamento = departamento;
        }

        public String getReferencia() {
            return referencia;
        }

        public void setReferencia(String referencia) {
            this.referencia = referencia;
        }

        public String getMetodoPago() {
            return metodoPago;
        }

        public void setMetodoPago(String metodoPago) {
            this.metodoPago = metodoPago;
        }
    }
}