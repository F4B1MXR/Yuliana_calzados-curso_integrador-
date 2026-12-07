package com.example.avance_n2.repository;

import com.example.avance_n2.models.Trabajador;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.Trabajador}: acceso a datos sin escribir SQL.
 */
public interface TrabajadorRepository extends JpaRepository<Trabajador, Integer> {
}