package com.example.avance_n2.monitoreo;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Monitoreo de rendimiento: anota en el log "rendimiento" cada petición
 * que tarda más de lo permitido (por defecto 1500 ms) y cada error 5xx.
 */
@Component
public class TiempoRespuestaFilter extends OncePerRequestFilter {

    private static final Logger RENDIMIENTO = LoggerFactory.getLogger("rendimiento");

    private final long limiteMs;

    public TiempoRespuestaFilter(@Value("${app.monitoreo.peticion-lenta-ms:1500}") long limiteMs) {
        this.limiteMs = limiteMs;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/img/")
            || uri.startsWith("/uploads/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        long inicio = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            int estado = response.getStatus();
            if (estado >= 500) {
                RENDIMIENTO.error("Error {} en {} {} ({} ms)", estado, request.getMethod(),
                    request.getRequestURI(), ms);
            } else if (ms > limiteMs) {
                RENDIMIENTO.warn("Petición lenta: {} {} tardó {} ms (límite {} ms)",
                    request.getMethod(), request.getRequestURI(), ms, limiteMs);
            } else {
                RENDIMIENTO.debug("{} {} -> {} en {} ms", request.getMethod(),
                    request.getRequestURI(), estado, ms);
            }
        }
    }
}
