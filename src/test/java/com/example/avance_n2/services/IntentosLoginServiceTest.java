package com.example.avance_n2.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class IntentosLoginServiceTest {

    static class RelojMovil extends Clock {
        Instant ahora = Instant.parse("2026-12-06T12:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    @Test
    void bloqueaTrasCincoFallosYDesbloqueaALos15Minutos() {
        RelojMovil reloj = new RelojMovil();
        IntentosLoginService servicio = new IntentosLoginService(reloj);

        for (int i = 1; i < IntentosLoginService.MAX_INTENTOS; i++) {
            assertFalse(servicio.registrarFallo("Ana@Correo.com"));
            assertFalse(servicio.estaBloqueado("ana@correo.com"));
        }
        assertTrue(servicio.registrarFallo("ana@correo.com"));
        assertTrue(servicio.estaBloqueado("ANA@correo.com"));

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(15));
        assertFalse(servicio.estaBloqueado("ana@correo.com"));
    }

    @Test
    void unLoginCorrectoReiniciaLosIntentos() {
        IntentosLoginService servicio = new IntentosLoginService(new RelojMovil());
        for (int i = 1; i < IntentosLoginService.MAX_INTENTOS; i++) {
            servicio.registrarFallo("ana@correo.com");
        }
        servicio.registrarExito("ana@correo.com");
        assertFalse(servicio.registrarFallo("ana@correo.com"));
        assertFalse(servicio.estaBloqueado("ana@correo.com"));
    }
}
