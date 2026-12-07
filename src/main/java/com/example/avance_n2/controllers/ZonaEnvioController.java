package com.example.avance_n2.controllers;

import com.example.avance_n2.models.ZonaEnvio;
import com.example.avance_n2.repository.ZonaEnvioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


/**
 * El administrador define los distritos con delivery y su precio
 */
@Controller
@RequestMapping("/admin/zonas-envio")
public class ZonaEnvioController {

    static final List<String> CIUDADES = List.of(
            "Lima", "Trujillo",
            "Amazonas", "Áncash", "Apurímac", "Arequipa", "Ayacucho", "Cajamarca", "Cusco", "Huancavelica", "Huánuco", "Ica", "Junín", "La Libertad (provincias)", "Lambayeque", "Lima (provincias)", "Loreto", "Madre de Dios", "Moquegua", "Pasco", "Piura", "Puno", "San Martín", "Tacna", "Tumbes", "Ucayali");

    private final ZonaEnvioRepository zonaEnvioRepository;

    public ZonaEnvioController(ZonaEnvioRepository zonaEnvioRepository) {
        this.zonaEnvioRepository = zonaEnvioRepository;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("zonas", zonaEnvioRepository.findAllByOrderByCiudadAscDistritoAsc());
        model.addAttribute("ciudades", CIUDADES);
        return "zonas-envio/lista";
    }

    // Cambiar el precio o activar/desactivar un distrito
    @PostMapping("/{id}")
    public String actualizar(
            @PathVariable Integer id,
            @RequestParam BigDecimal precioEnvio,
            @RequestParam(defaultValue = "false") boolean activo,
            RedirectAttributes redirectAttributes) {

        ZonaEnvio zona = zonaEnvioRepository.findById(id).orElse(null);
        if (zona == null) {
            return "redirect:/admin/zonas-envio";
        }

        if (precioEnvio == null || precioEnvio.signum() < 0) {
            redirectAttributes.addFlashAttribute(
                    "error", "El precio de envío no puede ser negativo.");
            return "redirect:/admin/zonas-envio";
        }

        zona.setPrecioEnvio(precioEnvio);
        zona.setActivo(activo);
        zonaEnvioRepository.save(zona);

        redirectAttributes.addFlashAttribute(
                "exito", "Se actualizó " + zona.getDistrito() + " (" + zona.getCiudad() + ").");
        return "redirect:/admin/zonas-envio";
    }

    // Agregar un distrito nuevo
    @PostMapping
    public String crear(
            @RequestParam String ciudad,
            @RequestParam String distrito,
            @RequestParam BigDecimal precioEnvio,
            RedirectAttributes redirectAttributes) {

        String nombreDistrito = distrito == null ? "" : distrito.trim();
        if (!CIUDADES.contains(ciudad)
                || nombreDistrito.isEmpty()
                || nombreDistrito.length() > 80
                || precioEnvio == null
                || precioEnvio.signum() < 0) {
            redirectAttributes.addFlashAttribute(
                    "error", "Revisa la ciudad, el distrito y el precio.");
            return "redirect:/admin/zonas-envio";
        }

        ZonaEnvio zona = new ZonaEnvio();
        zona.setCiudad(ciudad);
        zona.setDistrito(nombreDistrito);
        zona.setPrecioEnvio(precioEnvio);

        try {
            zonaEnvioRepository.saveAndFlush(zona);
        } catch (DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute(
                    "error", "Ese distrito ya está registrado en " + ciudad + ".");
            return "redirect:/admin/zonas-envio";
        }

        redirectAttributes.addFlashAttribute(
                "exito", "Distrito " + nombreDistrito + " agregado correctamente.");
        return "redirect:/admin/zonas-envio";
    }
}
