package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Caja;
import com.example.avance_n2.models.DetalleVentaFisica;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.ProductoVentaFisica;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.VentaFisica;

import com.example.avance_n2.repository.CajaRepository;
import com.example.avance_n2.repository.DetalleVentaFisicaRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;

import jakarta.transaction.Transactional;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.data.core.TypedPropertyPath;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro de ventas físicas en tienda por el vendedor (requiere caja abierta).
 */
@Controller
@RequestMapping("/ventas-fisicas")
public class VentaFisicaController {

    private final VentaFisicaRepository ventaFisicaRepository;
    private final DetalleVentaFisicaRepository detalleRepository;
    private final CajaRepository cajaRepository;
    private final ProductoVariacionRepository variacionRepository;

    public VentaFisicaController(
            VentaFisicaRepository ventaFisicaRepository,
            DetalleVentaFisicaRepository detalleRepository,
            CajaRepository cajaRepository,
            ProductoVariacionRepository variacionRepository) {

        this.ventaFisicaRepository = ventaFisicaRepository;
        this.detalleRepository = detalleRepository;
        this.cajaRepository = cajaRepository;
        this.variacionRepository = variacionRepository;
    }

    // Mostrar todas las ventas físicas
    @GetMapping
    public String listar(Model model) {
        model.addAttribute(
                "ventasFisicas",
                ventaFisicaRepository.findAll(
                        Sort.by(
                                Sort.Direction.DESC,
                                TypedPropertyPath.of(VentaFisica::getFechaVentFis))
                                .and(Sort.by(
                                        Sort.Direction.DESC,
                                        TypedPropertyPath.of(VentaFisica::getIdVentaFisica)))
                ));

        return "ventas-fisicas/lista";
    }

    // Mostrar formulario de nueva venta
    @GetMapping("/nuevo")
    public String nuevo(
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model) {
        return cargarFormulario(model, usuario);
    }

    // Registrar la venta y descontar el stock
    @PostMapping("/guardar")
    @Transactional
    public String guardar(
            @RequestParam(name = "idVariaciones", required = false)
            List<Integer> idVariaciones,
            @RequestParam(name = "cantidades", required = false)
            List<Integer> cantidades,
            @RequestParam String metodoPagoFis,
            @RequestParam(required = false) BigDecimal montoRecibido,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (idVariaciones == null || idVariaciones.isEmpty()
                || cantidades == null
                || idVariaciones.size() != cantidades.size()) {
            model.addAttribute("error", "Agrega al menos un producto a la venta.");
            return cargarFormulario(model, usuario);
        }

        Map<Integer, Integer> cantidadesPorVariacion = new LinkedHashMap<>();
        for (int i = 0; i < idVariaciones.size(); i++) {
            Integer idVariacion = idVariaciones.get(i);
            Integer cantidad = cantidades.get(i);

            if (idVariacion == null || cantidad == null || cantidad < 1) {
                model.addAttribute("error", "Revisa los productos y cantidades.");
                return cargarFormulario(model, usuario);
            }

            int cantidadExistente =
                    cantidadesPorVariacion.getOrDefault(idVariacion, 0);
            if (cantidadExistente > Integer.MAX_VALUE - cantidad) {
                model.addAttribute("error", "La cantidad solicitada no es válida.");
                return cargarFormulario(model, usuario);
            }

            cantidadesPorVariacion.put(idVariacion, cantidadExistente + cantidad);
        }

        // La venta se registra en la caja abierta del vendedor de la sesión
        Caja caja = cajaAbiertaDe(usuario);

        if (caja == null) {
            model.addAttribute("error",
                    "No tienes una caja abierta. Abre una caja antes de vender.");
            return cargarFormulario(model, usuario);
        }

        // Validar método de pago permitido por la base de datos
        if (metodoPagoFis == null
                || (!metodoPagoFis.equals("Tarjeta")
                && !metodoPagoFis.equals("Yape_Plin")
                && !metodoPagoFis.equals("Transferencia")
                && !metodoPagoFis.equals("Efectivo"))) {

            model.addAttribute("error", "Selecciona un método de pago válido.");
            return cargarFormulario(model, usuario);
        }

        List<DetalleVentaFisica> detalles = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> item
                : cantidadesPorVariacion.entrySet()) {
            ProductoVariacion variacion = variacionRepository
                    .findById(item.getKey())
                    .orElse(null);

            if (variacion == null
                    || variacion.getProducto().getEstadoProd()
                            != Producto.EstadoProducto.Activo) {
                model.addAttribute("error",
                        "Uno de los productos seleccionados ya no está disponible.");
                return cargarFormulario(model, usuario);
            }

            int cantidad = item.getValue();
            if (variacion.getStock() < cantidad) {
                model.addAttribute("error",
                        "Stock insuficiente para "
                                + variacion.getProducto().getModeloProd()
                                + ", talla " + variacion.getTalla()
                                + ". Unidades disponibles: " + variacion.getStock());
                return cargarFormulario(model, usuario);
            }

            BigDecimal precio = variacion.getProducto().getPrecioVenta();
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(cantidad));

            DetalleVentaFisica detalle = new DetalleVentaFisica();
            detalle.setVariacion(variacion);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);
            detalles.add(detalle);
            total = total.add(subtotal);
        }

        if ("Efectivo".equals(metodoPagoFis)
                && (montoRecibido == null || montoRecibido.compareTo(total) < 0)) {
            model.addAttribute("error",
                    "El monto recibido debe ser igual o mayor al total.");
            return cargarFormulario(model, usuario);
        }

        // Crear la venta
        VentaFisica venta = new VentaFisica();
        venta.setCaja(caja);

        // El vendedor es el responsable de la caja
        venta.setVendedor(caja.getVendedor());

        venta.setFechaVentFis(LocalDateTime.now());
        venta.setMetodoPagoFis(metodoPagoFis);
        venta.setEstadoPagoFis("Pagado");
        venta.setEstadoVentFis("Completada");
        venta.setTotalVentFis(total);

        // Guardar primero la venta para obtener su ID
        ventaFisicaRepository.save(venta);

        for (DetalleVentaFisica detalle : detalles) {
            detalle.setVentaFisica(venta);
            detalleRepository.save(detalle);

            ProductoVariacion variacion = detalle.getVariacion();
            variacion.setStock(variacion.getStock() - detalle.getCantidad());
            variacionRepository.save(variacion);
        }

        redirectAttributes.addFlashAttribute("exito", "Venta registrada exitosamente.");
        return "redirect:/ventas-fisicas";
    }

    // Volver a cargar los datos del formulario si hay un error
    private Caja cajaAbiertaDe(SesionUsuario usuario) {
        if (usuario == null
                || usuario.getIdUsuario() == null
                || !"Vendedor".equals(usuario.getRol())) {
            return null;
        }
        return cajaRepository
                .findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                        usuario.getIdUsuario(), Caja.EstadoCaja.Abierta)
                .orElse(null);
    }

    private String cargarFormulario(Model model, SesionUsuario usuario) {
        model.addAttribute("ventaFisica", new VentaFisica());

        // Solo se muestra la caja abierta del vendedor que inició sesión
        model.addAttribute("cajaAbierta", cajaAbiertaDe(usuario));

        cargarProductosDisponibles(model);

        return "ventas-fisicas/formulario";
    }

    private void cargarProductosDisponibles(Model model) {
        List<ProductoVariacion> variaciones = variacionRepository
                .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                        Producto.EstadoProducto.Activo, 0);
        Map<Integer, List<ProductoVariacion>> variacionesPorProducto =
                new LinkedHashMap<>();

        for (ProductoVariacion variacion : variaciones) {
            variacionesPorProducto
                    .computeIfAbsent(
                            variacion.getProducto().getIdProducto(),
                            ignored -> new ArrayList<>())
                    .add(variacion);
        }

        List<ProductoVentaFisica> productos = new ArrayList<>();
        for (List<ProductoVariacion> variacionesProducto
                : variacionesPorProducto.values()) {
            productos.add(new ProductoVentaFisica(
                    variacionesProducto.get(0).getProducto(),
                    variacionesProducto));
        }
        model.addAttribute("productosVenta", productos);
    }

    // Consultar una venta
    @GetMapping("/ver/{id}")
    public String ver(@PathVariable Integer id, Model model) {
        VentaFisica venta = ventaFisicaRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Venta física no encontrada"));

        model.addAttribute("ventaFisica", venta);
        return "ventas-fisicas/ver";
    }
}