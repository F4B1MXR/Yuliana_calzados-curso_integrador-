package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.repository.ProductoRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;

import java.util.List;

import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller 
public class InicioController {

    private final ProductoVariacionRepository variacionRepository;
    private final ProductoRepository productoRepository;

    public InicioController(
            ProductoVariacionRepository variacionRepository,
            ProductoRepository productoRepository) {
        this.variacionRepository = variacionRepository;
        this.productoRepository = productoRepository;
    }

    @GetMapping("/index")
    public String index(Model model) {
        List<ProductoVariacion> variaciones = variacionRepository
            .findByProducto_EstadoProdAndStockGreaterThanOrderByTallaAscColorPvAsc(
                Producto.EstadoProducto.Activo,
                0
            );

        // Las ofertas se leen de la BD: productos marcados por el administrador
        List<Producto> ofertas = productoRepository
            .findByEstadoProdAndEnOfertaTrueOrderByModeloProdAsc(
                Producto.EstadoProducto.Activo)
            .stream()
            .filter(Producto::isOfertaVigente)
            .toList();

        model.addAttribute("variaciones", variaciones);
        model.addAttribute("ofertas", ofertas);
        model.addAttribute("stockPorProducto", StockProductos.porProducto(variaciones));
        model.addAttribute("limiteUltimasUnidades", StockProductos.LIMITE_ULTIMAS_UNIDADES);
        return "index";
    }

    @GetMapping("/contacto")
    public String contacto() {
        return "contacto";
    }
}