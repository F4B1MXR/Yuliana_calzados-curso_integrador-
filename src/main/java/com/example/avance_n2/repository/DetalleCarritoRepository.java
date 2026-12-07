package com.example.avance_n2.repository;

import com.example.avance_n2.models.DetalleCarrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.DetalleCarrito}: acceso a datos sin escribir SQL.
 */
public interface DetalleCarritoRepository
        extends JpaRepository<DetalleCarrito, Integer> {

    List<DetalleCarrito> findByCarrito_IdCarrito(
        Integer idCarrito
    );

    Optional<DetalleCarrito>
    findByCarrito_IdCarritoAndVariacion_IdVariacion(
        Integer idCarrito,
        Integer idVariacion
    );
}