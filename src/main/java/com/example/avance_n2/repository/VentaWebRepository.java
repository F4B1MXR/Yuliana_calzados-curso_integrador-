package com.example.avance_n2.repository;

import com.example.avance_n2.models.VentaWeb;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.VentaWeb}: acceso a datos sin escribir SQL.
 */
public interface VentaWebRepository extends JpaRepository<VentaWeb, Integer> {

    @EntityGraph(attributePaths = {
            "carrito.usuario",
            "carrito.usuario.cliente"
    })
    List<VentaWeb> findAllByOrderByFechaVentWebDesc();

    List<VentaWeb> findTop5ByEstadoVentWebInOrderByFechaVentWebAsc(
            List<String> estados);

    Page<VentaWeb> findByCarrito_Usuario_IdUsuarioOrderByFechaVentWebDesc(
            Integer idUsuario,
            Pageable pageable);

    List<VentaWeb> findByFechaVentWebGreaterThanEqualAndFechaVentWebLessThan(
            LocalDateTime desde,
            LocalDateTime hasta);
}