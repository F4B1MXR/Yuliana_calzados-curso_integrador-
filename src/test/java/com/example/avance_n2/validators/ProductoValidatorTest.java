package com.example.avance_n2.validators;

import com.example.avance_n2.models.Categoria;
import com.example.avance_n2.models.Producto;

import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductoValidatorTest {

    private final ProductoValidator validator = new ProductoValidator();

    @Test
    void rechazaModeloVacioPrecioNegativoYCategoriaAusente() {
        Producto producto = new Producto();
        producto.setModeloProd(" ");
        producto.setPrecioProd(new BigDecimal("-1.00"));
        Errors errors = new BeanPropertyBindingResult(producto, "producto");

        validator.validate(producto, errors);

        assertTrue(errors.hasFieldErrors("modeloProd"));
        assertTrue(errors.hasFieldErrors("precioProd"));
        assertTrue(errors.hasFieldErrors("categoria"));
    }

    @Test
    void rechazaModeloMuyLargo() {
        Producto producto = new Producto();
        producto.setModeloProd("M".repeat(51));
        producto.setPrecioProd(new BigDecimal("10.00"));
        Categoria categoria = new Categoria();
        categoria.setIdCategoria(1);
        producto.setCategoria(categoria);
        Errors errors = new BeanPropertyBindingResult(producto, "producto");

        validator.validate(producto, errors);

        assertTrue(errors.hasFieldErrors("modeloProd"));
    }

    @Test
    void aceptaProductoValido() {
        Producto producto = new Producto();
        producto.setModeloProd("Modelo 1");
        producto.setPrecioProd(new BigDecimal("99.90"));
        Categoria categoria = new Categoria();
        categoria.setIdCategoria(1);
        producto.setCategoria(categoria);
        Errors errors = new BeanPropertyBindingResult(producto, "producto");

        validator.validate(producto, errors);

        assertFalse(errors.hasErrors());
    }

    @Test
    void rechazaOfertaSinPrecioOMayorAlPrecioNormal() {
        Producto producto = productoValido();
        producto.setEnOferta(true);
        Errors sinPrecio = new BeanPropertyBindingResult(producto, "producto");
        validator.validate(producto, sinPrecio);
        assertTrue(sinPrecio.hasFieldErrors("precioOferta"));

        producto.setPrecioOferta(new BigDecimal("120.00"));
        Errors mayor = new BeanPropertyBindingResult(producto, "producto");
        validator.validate(producto, mayor);
        assertTrue(mayor.hasFieldErrors("precioOferta"));
    }

    @Test
    void precioVentaUsaElPrecioDeOfertaSoloSiEstaVigente() {
        Producto producto = productoValido();
        producto.setPrecioOferta(new BigDecimal("79.90"));
        assertEquals(new BigDecimal("99.90"), producto.getPrecioVenta());

        producto.setEnOferta(true);
        Errors errors = new BeanPropertyBindingResult(producto, "producto");
        validator.validate(producto, errors);
        assertFalse(errors.hasErrors());
        assertEquals(new BigDecimal("79.90"), producto.getPrecioVenta());
    }

    private Producto productoValido() {
        Producto producto = new Producto();
        producto.setModeloProd("Modelo 1");
        producto.setPrecioProd(new BigDecimal("99.90"));
        Categoria categoria = new Categoria();
        categoria.setIdCategoria(1);
        producto.setCategoria(categoria);
        return producto;
    }
}
