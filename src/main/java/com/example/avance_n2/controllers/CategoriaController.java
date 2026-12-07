package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Categoria;
import com.example.avance_n2.repository.CategoriaRepository;
import com.example.avance_n2.validators.CategoriaValidator;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

/**
 * CRUD de categorías de productos para el administrador.
 */
@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaRepository categoriaRepository;
    private final CategoriaValidator categoriaValidator;

    public CategoriaController(
            CategoriaRepository categoriaRepository,
            CategoriaValidator categoriaValidator) {

        this.categoriaRepository = categoriaRepository;
        this.categoriaValidator = categoriaValidator;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute(
            "categorias",
            categoriaRepository.findAll()
        );

        return "categorias/listar";
    }

    @GetMapping("/nuevo")
    public String mostrarFormulario(Model model) {
        model.addAttribute("categoria", new Categoria());

        return "categorias/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("categoria") Categoria categoria,
            BindingResult resultado,
            RedirectAttributes redirectAttributes) {

        // Ejecutar nuestro validador personalizado
        categoriaValidator.validate(categoria, resultado);

        if (resultado.hasErrors()) {
            return "categorias/formulario";
        }

        boolean esNueva = categoria.getIdCategoria() == null;
        categoriaRepository.save(categoria);
        redirectAttributes.addFlashAttribute("exito", esNueva
                ? "Categoría creada exitosamente."
                : "Categoría actualizada exitosamente.");

        return "redirect:/categorias";
    }

    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable Integer id,
            Model model) {

        Categoria categoria = categoriaRepository.findById(id)
            .orElseThrow(() ->
                new IllegalArgumentException(
                    "Categoría no encontrada: " + id
                )
            );

        model.addAttribute("categoria", categoria);

        return "categorias/formulario";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Integer id) {

        categoriaRepository.deleteById(id);

        return "redirect:/categorias";
    }
}