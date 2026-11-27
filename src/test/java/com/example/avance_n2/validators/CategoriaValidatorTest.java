package com.example.avance_n2.validators;

import com.example.avance_n2.models.Categoria;

import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoriaValidatorTest {

    private final CategoriaValidator validator = new CategoriaValidator();

    @Test
    void supportsCategoriaOnly() {
        assertTrue(validator.supports(Categoria.class));
        assertFalse(validator.supports(String.class));
    }

    @Test
    void rechazaNombreVacio() {
        Categoria categoria = new Categoria();
        categoria.setNombreCat("   ");
        Errors errors = new BeanPropertyBindingResult(
            categoria,
            "categoria"
        );

        validator.validate(categoria, errors);

        assertTrue(errors.hasFieldErrors("nombreCat"));
        assertTrue(errors.getFieldError("nombreCat").getCode()
            .equals("nombre.vacio"));
    }

    @Test
    void rechazaNombreMuyLargo() {
        Categoria categoria = new Categoria();
        categoria.setNombreCat("A".repeat(101));
        Errors errors = new BeanPropertyBindingResult(
            categoria,
            "categoria"
        );

        validator.validate(categoria, errors);

        assertTrue(errors.hasFieldErrors("nombreCat"));
        assertTrue(errors.getFieldError("nombreCat").getCode()
            .equals("nombre.longitud"));
    }

    @Test
    void rechazaDescripcionMuyLarga() {
        Categoria categoria = new Categoria();
        categoria.setNombreCat("Calzado");
        categoria.setDescripcionCat("D".repeat(501));
        Errors errors = new BeanPropertyBindingResult(
            categoria,
            "categoria"
        );

        validator.validate(categoria, errors);

        assertTrue(errors.hasFieldErrors("descripcionCat"));
    }

    @Test
    void aceptaCategoriaValida() {
        Categoria categoria = new Categoria();
        categoria.setNombreCat("Calzado");
        categoria.setDescripcionCat("Colección disponible");
        Errors errors = new BeanPropertyBindingResult(
            categoria,
            "categoria"
        );

        validator.validate(categoria, errors);

        assertFalse(errors.hasErrors());
    }
}
