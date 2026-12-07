package com.example.avance_n2.repository;

import com.example.avance_n2.models.Caja;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.Caja}: acceso a datos sin escribir SQL.
 */
public interface CajaRepository extends JpaRepository<Caja, Integer> {

    // Cajas de un vendedor, para que cada vendedor vea solo las suyas
    List<Caja> findByVendedor_IdTrabajador(Integer idTrabajador, Sort sort);

    // Caja abierta de un vendedor (como máximo debe existir una)
    Optional<Caja> findFirstByVendedor_IdTrabajadorAndEstadoCaja(
            Integer idTrabajador, Caja.EstadoCaja estadoCaja);
}
