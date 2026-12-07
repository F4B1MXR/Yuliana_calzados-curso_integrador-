package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Caja;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.VentaFisica;
import com.example.avance_n2.repository.CajaRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.core.TypedPropertyPath;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de cajas: apertura, cierre y consulta de cajas de venta física.
 */
@Controller
@RequestMapping("/cajas")
public class CajaController {

    static final String ROL_ADMINISTRADOR = "Administrador";
    static final String ROL_VENDEDOR = "Vendedor";
    static final String AVISO_CAJA_ABIERTA =
            "Ya tienes una caja abierta. Debes cerrarla antes de crear una nueva.";
    static final int MAX_OBSERVACION = 500;

    private final CajaRepository cajaRepository;
    private final TrabajadorRepository trabajadorRepository;
    private final VentaFisicaRepository ventaFisicaRepository;

    public CajaController(
            CajaRepository cajaRepository,
            TrabajadorRepository trabajadorRepository,
            VentaFisicaRepository ventaFisicaRepository) {
        this.cajaRepository = cajaRepository;
        this.trabajadorRepository = trabajadorRepository;
        this.ventaFisicaRepository = ventaFisicaRepository;
    }

    // Mostrar las cajas: el administrador ve todas, el vendedor solo las suyas
    @GetMapping
    public String listar(
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model) {

        Sort orden = Sort.by(
                Sort.Direction.DESC,
                TypedPropertyPath.of(Caja::getFechaAperturaCaja))
                .and(Sort.by(
                        Sort.Direction.DESC,
                        TypedPropertyPath.of(Caja::getIdCaja)));

        boolean esAdmin = esAdministrador(usuario);
        List<Caja> cajas;

        if (esAdmin) {
            cajas = cajaRepository.findAll(orden);
        } else if (esVendedor(usuario)) {
            cajas = cajaRepository.findByVendedor_IdTrabajador(
                    usuario.getIdUsuario(), orden);
        } else {
            cajas = List.of();
        }

        model.addAttribute("cajas", cajas);
        model.addAttribute("esAdmin", esAdmin);
        return "cajas/lista";
    }

    // Mostrar formulario para abrir una caja a nombre del vendedor de la sesión
    @GetMapping("/nuevo")
    public String nuevo(
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model,
            RedirectAttributes redirectAttributes) {

        Trabajador vendedor = vendedorDeSesion(usuario);
        if (vendedor == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Solo un vendedor puede abrir una caja.");
            return "redirect:/cajas";
        }

        if (tieneCajaAbierta(vendedor)) {
            redirectAttributes.addFlashAttribute("aviso", AVISO_CAJA_ABIERTA);
            return "redirect:/cajas";
        }

        Caja caja = new Caja();
        caja.setVendedor(vendedor);
        model.addAttribute("caja", caja);
        return "cajas/formulario";
    }

    // Guardar una caja nueva o actualizar el monto inicial de una existente
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("caja") Caja caja,
            BindingResult resultado,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model,
            RedirectAttributes redirectAttributes) {

        Trabajador vendedor = vendedorDeSesion(usuario);
        if (vendedor == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Solo un vendedor puede abrir una caja.");
            return "redirect:/cajas";
        }

        boolean esNueva = caja.getIdCaja() == null;

        if (esNueva) {
            // Un vendedor solo puede tener una caja abierta
            if (tieneCajaAbierta(vendedor)) {
                redirectAttributes.addFlashAttribute("aviso", AVISO_CAJA_ABIERTA);
                return "redirect:/cajas";
            }

            caja.setFechaAperturaCaja(LocalDateTime.now());
            caja.setEstadoCaja(Caja.EstadoCaja.Abierta);
            caja.setMontoFinalCaja(null);
            caja.setFechaCierreCaja(null);
            caja.setObservacionCaja(null);
        } else {
            Caja cajaExistente = cajaRepository.findById(caja.getIdCaja())
                    .orElse(null);

            // Solo el dueño puede editar su caja, y solo si sigue abierta
            if (cajaExistente == null
                    || !esDuenio(cajaExistente, usuario)
                    || cajaExistente.getEstadoCaja() == Caja.EstadoCaja.Cerrada) {
                return "redirect:/cajas";
            }

            caja.setFechaAperturaCaja(cajaExistente.getFechaAperturaCaja());
            caja.setFechaCierreCaja(cajaExistente.getFechaCierreCaja());
            caja.setEstadoCaja(cajaExistente.getEstadoCaja());
            caja.setMontoFinalCaja(cajaExistente.getMontoFinalCaja());
            caja.setObservacionCaja(cajaExistente.getObservacionCaja());
        }

        // El vendedor siempre es el de la cuenta que inició sesión
        caja.setVendedor(vendedor);

        if (resultado.hasErrors()) {
            return "cajas/formulario";
        }

        cajaRepository.save(caja);

        redirectAttributes.addFlashAttribute(
                "exito",
                esNueva ? "Caja creada exitosamente." : "Caja actualizada exitosamente.");
        return "redirect:/cajas";
    }

    // Mostrar formulario para editar el monto inicial de una caja propia
    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable Integer id,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model) {

        Caja caja = cajaRepository.findById(id).orElse(null);

        if (caja == null
                || !esDuenio(caja, usuario)
                || caja.getEstadoCaja() == Caja.EstadoCaja.Cerrada) {
            return "redirect:/cajas";
        }

        model.addAttribute("caja", caja);
        return "cajas/formulario";
    }

    // Mostrar el formulario para cerrar una caja
    @GetMapping("/cerrar/{id}")
    public String mostrarCerrar(
            @PathVariable Integer id,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            Model model) {

        Caja caja = cajaRepository.findById(id).orElse(null);

        if (caja == null
                || !puedeGestionar(caja, usuario)
                || caja.getEstadoCaja() == Caja.EstadoCaja.Cerrada) {
            return "redirect:/cajas";
        }

        LocalDateTime fechaConsulta = LocalDateTime.now();
        ResumenCaja resumen = calcularResumen(caja, fechaConsulta);

        model.addAttribute("caja", caja);
        model.addAttribute("esAdmin", esAdministrador(usuario));
        model.addAttribute("totalVentas", resumen.totalVentas());
        model.addAttribute("cantidadVentas", resumen.cantidadVentas());
        model.addAttribute("totalEfectivo", resumen.totalEfectivo());
        model.addAttribute("totalTarjeta", resumen.totalTarjeta());
        model.addAttribute("totalYapePlin", resumen.totalYapePlin());
        model.addAttribute("totalTransferencia", resumen.totalTransferencia());
        model.addAttribute("totalOtros", resumen.totalOtros());
        model.addAttribute(
                "hayTransferencias",
                resumen.totalTransferencia().compareTo(BigDecimal.ZERO) > 0);
        model.addAttribute(
                "hayOtrosPagos",
                resumen.totalOtros().compareTo(BigDecimal.ZERO) > 0);
        model.addAttribute("montoInicial", montoInicial(caja));
        model.addAttribute("montoRegistrado", resumen.montoRegistrado());
        model.addAttribute("fechaConsulta", fechaConsulta);

        return "cajas/cerrar";
    }

    // Registrar el cierre de una caja con el monto calculado automáticamente
    @PostMapping("/cerrar/{id}")
    public String cerrar(
            @PathVariable Integer id,
            @RequestParam(name = "observacionCaja", required = false)
            String observacionCaja,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            RedirectAttributes redirectAttributes) {

        Caja caja = cajaRepository.findById(id).orElse(null);

        if (caja == null
                || !puedeGestionar(caja, usuario)
                || caja.getEstadoCaja() == Caja.EstadoCaja.Cerrada) {
            return "redirect:/cajas";
        }

        String observacion = observacionCaja == null ? "" : observacionCaja.trim();
        if (observacion.length() > MAX_OBSERVACION) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "La observación no puede superar los "
                            + MAX_OBSERVACION + " caracteres.");
            return "redirect:/cajas/cerrar/" + id;
        }

        LocalDateTime fechaCierre = LocalDateTime.now();
        ResumenCaja resumen = calcularResumen(caja, fechaCierre);

        caja.setMontoFinalCaja(resumen.montoRegistrado());
        caja.setObservacionCaja(observacion.isEmpty() ? null : observacion);
        caja.setFechaCierreCaja(fechaCierre);
        caja.setEstadoCaja(Caja.EstadoCaja.Cerrada);

        cajaRepository.save(caja);

        redirectAttributes.addFlashAttribute("exito", "Caja cerrada correctamente.");
        return "redirect:/cajas";
    }

    // Eliminar una caja (el administrador cualquiera, el vendedor solo las suyas)
    @PostMapping("/eliminar/{id}")
    public String eliminar(
            @PathVariable Integer id,
            @SessionAttribute(name = "usuarioSesion", required = false)
            SesionUsuario usuario,
            RedirectAttributes redirectAttributes) {

        Caja caja = cajaRepository.findById(id).orElse(null);

        if (caja == null || !puedeGestionar(caja, usuario)) {
            return "redirect:/cajas";
        }

        // Las ventas guardan la caja en la que se registraron
        if (ventaFisicaRepository.existsByCaja_IdCaja(id)) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la caja #" + id
                            + " porque tiene ventas registradas.");
            return "redirect:/cajas";
        }

        cajaRepository.delete(caja);
        redirectAttributes.addFlashAttribute("exito", "Caja eliminada correctamente.");
        return "redirect:/cajas";
    }

    // Suma las ventas pagadas de la caja desde su apertura
    private ResumenCaja calcularResumen(Caja caja, LocalDateTime hasta) {
        List<VentaFisica> ventas = ventaFisicaRepository
                .findByCaja_IdCajaAndFechaVentFisGreaterThanEqualAndFechaVentFisLessThanAndEstadoPagoFis(
                        caja.getIdCaja(),
                        caja.getFechaAperturaCaja(),
                        hasta,
                        "Pagado");

        BigDecimal totalVentas = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalTarjeta = BigDecimal.ZERO;
        BigDecimal totalYapePlin = BigDecimal.ZERO;
        BigDecimal totalTransferencia = BigDecimal.ZERO;
        BigDecimal totalOtros = BigDecimal.ZERO;

        for (VentaFisica venta : ventas) {
            BigDecimal totalVenta = venta.getTotalVentFis();
            totalVentas = totalVentas.add(totalVenta);

            switch (venta.getMetodoPagoFis()) {
                case "Efectivo" -> totalEfectivo = totalEfectivo.add(totalVenta);
                case "Tarjeta" -> totalTarjeta = totalTarjeta.add(totalVenta);
                case "Yape_Plin" -> totalYapePlin = totalYapePlin.add(totalVenta);
                case "Transferencia" ->
                    totalTransferencia = totalTransferencia.add(totalVenta);
                default -> totalOtros = totalOtros.add(totalVenta);
            }
        }

        return new ResumenCaja(
                ventas.size(),
                totalVentas,
                totalEfectivo,
                totalTarjeta,
                totalYapePlin,
                totalTransferencia,
                totalOtros,
                montoInicial(caja).add(totalVentas));
    }

    private BigDecimal montoInicial(Caja caja) {
        return caja.getMontoInicialCaja() == null
                ? BigDecimal.ZERO
                : caja.getMontoInicialCaja();
    }

    private Trabajador vendedorDeSesion(SesionUsuario usuario) {
        if (!esVendedor(usuario)) {
            return null;
        }
        return trabajadorRepository.findById(usuario.getIdUsuario()).orElse(null);
    }

    private boolean tieneCajaAbierta(Trabajador vendedor) {
        Optional<Caja> abierta = cajaRepository
                .findFirstByVendedor_IdTrabajadorAndEstadoCaja(
                        vendedor.getIdTrabajador(), Caja.EstadoCaja.Abierta);
        return abierta.isPresent();
    }

    private boolean puedeGestionar(Caja caja, SesionUsuario usuario) {
        return esAdministrador(usuario) || esDuenio(caja, usuario);
    }

    private boolean esDuenio(Caja caja, SesionUsuario usuario) {
        return esVendedor(usuario)
                && caja.getVendedor() != null
                && usuario.getIdUsuario() != null
                && usuario.getIdUsuario().equals(caja.getVendedor().getIdTrabajador());
    }

    private boolean esAdministrador(SesionUsuario usuario) {
        return usuario != null && ROL_ADMINISTRADOR.equals(usuario.getRol());
    }

    private boolean esVendedor(SesionUsuario usuario) {
        return usuario != null
                && usuario.getIdUsuario() != null
                && ROL_VENDEDOR.equals(usuario.getRol());
    }

    private record ResumenCaja(
            int cantidadVentas,
            BigDecimal totalVentas,
            BigDecimal totalEfectivo,
            BigDecimal totalTarjeta,
            BigDecimal totalYapePlin,
            BigDecimal totalTransferencia,
            BigDecimal totalOtros,
            BigDecimal montoRegistrado) {
    }
}
