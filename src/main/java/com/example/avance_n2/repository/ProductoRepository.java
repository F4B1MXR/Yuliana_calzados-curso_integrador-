package com.example.avance_n2.repository;

import com.example.avance_n2.models.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository
        extends JpaRepository<Producto, Integer> {

    List<Producto> findByEstadoProdOrderByModeloProdAsc(
        Producto.EstadoProducto estadoProd
    );

    // Productos activos marcados como oferta por el administrador
    List<Producto> findByEstadoProdAndEnOfertaTrueOrderByModeloProdAsc(
        Producto.EstadoProducto estadoProd
    );
}