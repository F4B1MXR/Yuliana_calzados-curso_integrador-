package com.example.avance_n2.services;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

// Protección contra fuerza bruta (OWASP A07): tras 5 intentos fallidos
// seguidos, la cuenta queda bloqueada 15 minutos.
@Service
public class IntentosLoginService {

    public static final int MAX_INTENTOS = 5;
    public static final Duration TIEMPO_BLOQUEO = Duration.ofMinutes(15);

    private record Registro(int fallidos, Instant bloqueadoHasta) { }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final Clock reloj;

    public IntentosLoginService() {
        this(Clock.systemUTC());
    }

    IntentosLoginService(Clock reloj) {
        this.reloj = reloj;
    }

    /** Registra un intento fallido. Devuelve true si con este intento la cuenta quedó bloqueada. */
    public boolean registrarFallo(String correo) {
        String clave = normalizar(correo);
        if (clave.isEmpty()) {
            return false;
        }
        Registro nuevo = registros.compute(clave, (k, actual) -> {
            int fallidos = (actual == null || bloqueoVencido(actual)) ? 1 : actual.fallidos() + 1;
            Instant hasta = fallidos >= MAX_INTENTOS ? reloj.instant().plus(TIEMPO_BLOQUEO) : null;
            return new Registro(fallidos, hasta);
        });
        return nuevo.fallidos() == MAX_INTENTOS;
    }

    public void registrarExito(String correo) {
        registros.remove(normalizar(correo));
    }

    public boolean estaBloqueado(String correo) {
        Registro registro = registros.get(normalizar(correo));
        if (registro == null || registro.bloqueadoHasta() == null) {
            return false;
        }
        if (bloqueoVencido(registro)) {
            registros.remove(normalizar(correo));
            return false;
        }
        return true;
    }

    private boolean bloqueoVencido(Registro registro) {
        return registro.bloqueadoHasta() != null
            && !reloj.instant().isBefore(registro.bloqueadoHasta());
    }

    private static String normalizar(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }
}
