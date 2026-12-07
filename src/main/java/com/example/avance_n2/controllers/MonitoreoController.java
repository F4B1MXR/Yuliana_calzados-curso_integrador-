package com.example.avance_n2.controllers;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.avance_n2.mantenimiento.TareasProgramadas;
import com.example.avance_n2.monitoreo.MetricasNegocio;
import com.example.avance_n2.services.RespaldoService;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

/**
 * Panel "Monitoreo" del administrador: muestra en una sola pantalla la salud
 * del sistema, el rendimiento, las métricas del negocio, las tareas
 * automáticas y los últimos eventos de los logs.
 */
@Controller
@RequestMapping("/admin/monitoreo")
public class MonitoreoController {

    private final DataSource dataSource;
    private final MeterRegistry registry;
    private final MetricasNegocio metricas;
    private final RespaldoService respaldoService;
    private final TareasProgramadas tareas;
    private final Path carpetaLogs;

    public MonitoreoController(DataSource dataSource, MeterRegistry registry,
            MetricasNegocio metricas, RespaldoService respaldoService,
            TareasProgramadas tareas,
            @Value("${app.logs-dir:logs}") String carpetaLogs) {
        this.dataSource = dataSource;
        this.registry = registry;
        this.metricas = metricas;
        this.respaldoService = respaldoService;
        this.tareas = tareas;
        this.carpetaLogs = Path.of(carpetaLogs);
    }

    @GetMapping
    public String ver(Model model) throws IOException {
        // Salud
        boolean bdOk;
        try (Connection c = dataSource.getConnection()) {
            bdOk = c.isValid(2);
        } catch (Exception ex) {
            bdOk = false;
        }
        File disco = new File(".").getAbsoluteFile();
        long libreMb = disco.getUsableSpace() / (1024 * 1024);
        List<RespaldoService.Respaldo> respaldos = respaldoService.listar();
        model.addAttribute("bdOk", bdOk);
        model.addAttribute("discoLibreMb", libreMb);
        model.addAttribute("discoOk", libreMb > 500);
        model.addAttribute("ultimoRespaldo", respaldos.isEmpty() ? null : respaldos.get(0));

        // Rendimiento
        Runtime rt = Runtime.getRuntime();
        long usadaMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMb = rt.maxMemory() / (1024 * 1024);
        model.addAttribute("memoriaUsadaMb", usadaMb);
        model.addAttribute("memoriaMaxMb", maxMb);
        model.addAttribute("memoriaPct", maxMb == 0 ? 0 : usadaMb * 100 / maxMb);
        model.addAttribute("cpuPct", valor("process.cpu.usage") * 100);
        model.addAttribute("hilos", (long) valor("jvm.threads.live"));
        Duration uptime = Duration.ofMillis(ManagementFactory.getRuntimeMXBean().getUptime());
        model.addAttribute("uptime", String.format("%d h %d min", uptime.toHours(), uptime.toMinutesPart()));

        long peticiones = 0;
        double totalMs = 0;
        double maxMs = 0;
        long errores = 0;
        for (Timer t : registry.find("http.server.requests").timers()) {
            peticiones += t.count();
            totalMs += t.totalTime(TimeUnit.MILLISECONDS);
            maxMs = Math.max(maxMs, t.max(TimeUnit.MILLISECONDS));
            String estado = t.getId().getTag("status");
            if (estado != null && estado.startsWith("5")) {
                errores += t.count();
            }
        }
        model.addAttribute("peticiones", peticiones);
        model.addAttribute("promedioMs", peticiones == 0 ? 0 : Math.round(totalMs / peticiones));
        model.addAttribute("maxMs", Math.round(maxMs));
        model.addAttribute("errores5xx", errores);

        // Negocio
        Map<String, Object> negocio = new LinkedHashMap<>();
        negocio.put("Productos activos", (long) metricas.productosActivos());
        negocio.put("Pedidos pendientes", (long) metricas.pedidosPendientes());
        negocio.put("Variaciones con stock bajo", (long) metricas.variacionesStockBajo());
        negocio.put("Pedidos web creados*", contador(MetricasNegocio.PEDIDOS_WEB));
        negocio.put("Pagos aprobados*", contador(MetricasNegocio.PAGOS_APROBADOS));
        negocio.put("Logins correctos*", contador(MetricasNegocio.LOGIN_CORRECTO));
        negocio.put("Logins fallidos*", contador(MetricasNegocio.LOGIN_FALLIDO));
        negocio.put("Respaldos creados*", contador(MetricasNegocio.RESPALDOS));
        model.addAttribute("negocio", negocio);

        // Tareas automáticas y logs
        model.addAttribute("tareas", tareas.getUltimasEjecuciones());
        model.addAttribute("logSeguridad", ultimasLineas("seguridad.txt", 8));
        model.addAttribute("logRendimiento", ultimasLineas("rendimiento.txt", 8));
        model.addAttribute("logMantenimiento", ultimasLineas("mantenimiento.txt", 8));
        return "monitoreo/panel";
    }

    private double valor(String nombre) {
        var gauge = registry.find(nombre).gauge();
        return gauge == null ? 0 : gauge.value();
    }

    private long contador(String nombre) {
        Counter c = registry.find(nombre).counter();
        return c == null ? 0 : (long) c.count();
    }

    private List<String> ultimasLineas(String archivo, int cantidad) {
        Path ruta = carpetaLogs.resolve(archivo);
        if (!Files.isReadable(ruta)) {
            return List.of();
        }
        try {
            List<String> lineas = Files.readAllLines(ruta, StandardCharsets.UTF_8);
            List<String> ultimas = new ArrayList<>(
                lineas.subList(Math.max(0, lineas.size() - cantidad), lineas.size()));
            java.util.Collections.reverse(ultimas);
            return ultimas;
        } catch (IOException ex) {
            return List.of();
        }
    }
}
