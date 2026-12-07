package com.example.avance_n2.repository;

import com.example.avance_n2.models.VentaFisica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.VentaFisica}: acceso a datos sin escribir SQL.
 */
public interface VentaFisicaRepository
        extends JpaRepository<VentaFisica, Integer> {

    List<VentaFisica> findByFechaVentFisGreaterThanEqualAndFechaVentFisLessThan(
            LocalDateTime desde,
            LocalDateTime hasta);

    List<VentaFisica> findByCaja_IdCajaAndFechaVentFisGreaterThanEqualAndFechaVentFisLessThanAndEstadoPagoFis(
            Integer idCaja,
            LocalDateTime desde,
            LocalDateTime hasta,
            String estadoPagoFis);

    boolean existsByCaja_IdCaja(Integer idCaja);
}
