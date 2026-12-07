package com.example.avance_n2.models;

import java.util.List;

/**
 * Modelo ProductoVentaFisica: entidad o formulario de la capa de datos (MVC - Modelo).
 */
public class ProductoVentaFisica {

    private final Producto producto;
    private final List<ProductoVariacion> variaciones;

    public ProductoVentaFisica(
            Producto producto,
            List<ProductoVariacion> variaciones) {
        this.producto = producto;
        this.variaciones = List.copyOf(variaciones);
    }

    public Producto getProducto() {
        return producto;
    }

    public List<ProductoVariacion> getVariaciones() {
        return variaciones;
    }

    public long getStockTotal() {
        return variaciones.stream()
                .mapToLong(ProductoVariacion::getStock)
                .sum();
    }
}
