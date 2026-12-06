package com.example.avance_n2.controllers;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.avance_n2.models.Producto;
import com.example.avance_n2.repository.ProductoRepository;

// Sección "Ofertas" del administrador: elegir qué productos salen en
// "Ofertas especiales" del inicio y a qué precio.
@Controller
@RequestMapping("/admin/ofertas")
public class OfertaController {

    private final ProductoRepository productoRepository;

    public OfertaController(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public String listar(Model model) {
        List<Producto> productos = productoRepository
            .findByEstadoProdOrderByModeloProdAsc(Producto.EstadoProducto.Activo);

        model.addAttribute("ofertas", productos.stream()
            .filter(Producto::isEnOferta).toList());
        model.addAttribute("productosSinOferta", productos.stream()
            .filter(p -> !p.isEnOferta()).toList());
        return "ofertas/lista";
    }

    // Agrega un producto a ofertas o cambia su precio de oferta
    @PostMapping
    public String guardar(
            @RequestParam Integer idProducto,
            @RequestParam(required = false) BigDecimal precioOferta,
            RedirectAttributes redirectAttributes) {

        Producto producto = productoRepository.findById(idProducto).orElse(null);
        if (producto == null) {
            redirectAttributes.addFlashAttribute("error", "El producto no existe.");
            return "redirect:/admin/ofertas";
        }

        String error = validarPrecio(producto, precioOferta);
        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/admin/ofertas";
        }

        boolean yaEstabaEnOferta = producto.isEnOferta();
        producto.setEnOferta(true);
        producto.setPrecioOferta(precioOferta);
        productoRepository.save(producto);

        redirectAttributes.addFlashAttribute("exito", yaEstabaEnOferta
            ? "Oferta actualizada exitosamente."
            : "Oferta creada exitosamente.");
        return "redirect:/admin/ofertas";
    }

    @PostMapping("/{id}/quitar")
    public String quitar(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        productoRepository.findById(id).ifPresent(producto -> {
            producto.setEnOferta(false);
            producto.setPrecioOferta(null);
            productoRepository.save(producto);
        });
        redirectAttributes.addFlashAttribute("exito", "Producto quitado de ofertas.");
        return "redirect:/admin/ofertas";
    }

    static String validarPrecio(Producto producto, BigDecimal precioOferta) {
        if (precioOferta == null || precioOferta.signum() <= 0) {
            return "Ingresa un precio de oferta mayor que 0.";
        }
        if (producto.getPrecioProd() != null
                && precioOferta.compareTo(producto.getPrecioProd()) >= 0) {
            return "El precio de oferta de " + producto.getModeloProd()
                + " debe ser menor que su precio normal (S/ "
                + producto.getPrecioProd() + ").";
        }
        return null;
    }
}
