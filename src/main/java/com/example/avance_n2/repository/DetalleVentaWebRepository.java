package com.example.avance_n2.repository;

import com.example.avance_n2.models.DetalleVentaWeb;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DetalleVentaWebRepository
        extends JpaRepository<DetalleVentaWeb, Integer> {

    List<DetalleVentaWeb> findByVentaWeb_IdVentaWeb(Integer idVentaWeb);

    @Query("""
            SELECT detalle
            FROM DetalleVentaWeb detalle
            JOIN FETCH detalle.ventaWeb venta
            JOIN FETCH detalle.variacion variacion
            JOIN FETCH variacion.producto
            WHERE venta.idVentaWeb IN :idVentas
            ORDER BY venta.idVentaWeb, detalle.idDetalleWeb
            """)
    List<DetalleVentaWeb> findByVentaWebIdsWithProducto(
            @Param("idVentas") List<Integer> idVentas);
}