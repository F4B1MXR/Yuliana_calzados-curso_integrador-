package com.example.avance_n2.monitoreo;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import com.example.avance_n2.services.RespaldoService;

/**
 * Salud de los respaldos: aparece en /actuator/health como "respaldos".
 * Avisa si no hay respaldos o si el último tiene más de 26 horas
 * (el respaldo automático corre cada noche).
 */
@Component("respaldos")
public class RespaldosHealthIndicator implements HealthIndicator {

    private final RespaldoService respaldoService;

    public RespaldosHealthIndicator(RespaldoService respaldoService) {
        this.respaldoService = respaldoService;
    }

    @Override
    public Health health() {
        try {
            List<RespaldoService.Respaldo> respaldos = respaldoService.listar();
            if (respaldos.isEmpty()) {
                return Health.up().withDetail("cantidad", 0)
                    .withDetail("alerta", "Aún no hay respaldos").build();
            }
            RespaldoService.Respaldo ultimo = respaldos.get(0);
            long horas = Duration.between(ultimo.fecha(), LocalDateTime.now()).toHours();
            Health.Builder salud = Health.up()
                .withDetail("cantidad", respaldos.size())
                .withDetail("ultimo", ultimo.nombre())
                .withDetail("horasDesdeUltimo", horas);
            if (horas > 26) {
                salud.withDetail("alerta", "El último respaldo tiene más de 26 horas");
            }
            return salud.build();
        } catch (Exception ex) {
            return Health.down(ex).build();
        }
    }
}
