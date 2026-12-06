package com.example.avance_n2.repository;

import com.example.avance_n2.models.ZonaEnvio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZonaEnvioRepository extends JpaRepository<ZonaEnvio, Integer> {

    // Distritos disponibles para el cliente en el checkout
    List<ZonaEnvio> findByActivoTrueOrderByCiudadAscDistritoAsc();

    // Todos los distritos, para que el administrador edite precios
    List<ZonaEnvio> findAllByOrderByCiudadAscDistritoAsc();
}
