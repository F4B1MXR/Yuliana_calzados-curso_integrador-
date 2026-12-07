package com.example.avance_n2.repository;

import com.example.avance_n2.models.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.Categoria}: acceso a datos sin escribir SQL.
 */
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

}