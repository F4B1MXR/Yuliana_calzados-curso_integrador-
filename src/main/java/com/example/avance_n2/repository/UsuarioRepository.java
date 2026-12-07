package com.example.avance_n2.repository;

import com.example.avance_n2.models.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repositorio JPA (capa DAO) de la entidad {@link com.example.avance_n2.models.Usuario}: acceso a datos sin escribir SQL.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByCorreoUsu(String correoUsu);

    boolean existsByCorreoUsu(String correoUsu);
}
