package com.example.avance_n2.repository;

import com.example.avance_n2.models.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.Cliente}: acceso a datos sin escribir SQL.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Integer> {
}
