package com.example.avance_n2.mantenimiento;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.monitoreo.MetricasNegocio;
import com.example.avance_n2.repository.VentaWebRepository;
import com.example.avance_n2.services.MercadoPagoService;
import com.example.avance_n2.services.RespaldoService;

/**
 * Tareas automáticas de mantenimiento (cron jobs). Los horarios se
 * configuran en application.properties con expresiones cron de Spring
 * (segundo minuto hora día mes día-semana).
 *
 * <ul>
 *   <li>Respaldo diario de la base de datos y limpieza de respaldos antiguos.</li>
 *   <li>Sincronización de pagos pendientes con Mercado Pago.</li>
 *   <li>Reporte diario del estado de la tienda en el log.</li>
 * </ul>
 */
@Component
public class TareasProgramadas {

    private static final Logger LOG = LoggerFactory.getLogger("mantenimiento");

    /** Última ejecución de cada tarea, para mostrarla en el panel de Monitoreo. */
    private final Map<String, String> ultimasEjecuciones = new ConcurrentHashMap<>();

    private final RespaldoService respaldoService;
    private final VentaWebRepository ventaWebRepository;
    private final MercadoPagoService mercadoPagoService;
    private final MetricasNegocio metricas;
    private final int diasRespaldos;
    private final int minimoRespaldos;

    public TareasProgramadas(RespaldoService respaldoService,
            VentaWebRepository ventaWebRepository,
            MercadoPagoService mercadoPagoService,
            MetricasNegocio metricas,
            @Value("${app.mantenimiento.respaldos-dias:7}") int diasRespaldos,
            @Value("${app.mantenimiento.respaldos-minimo:3}") int minimoRespaldos) {
        this.respaldoService = respaldoService;
        this.ventaWebRepository = ventaWebRepository;
        this.mercadoPagoService = mercadoPagoService;
        this.metricas = metricas;
        this.diasRespaldos = diasRespaldos;
        this.minimoRespaldos = minimoRespaldos;
    }

    /** Cada noche (2:00 a. m. por defecto): crea un respaldo y borra los antiguos. */
    @Scheduled(cron = "${app.mantenimiento.respaldo-cron:0 0 2 * * *}")
    public void respaldoDiario() {
        try {
            String nombre = respaldoService.crear();
            int borrados = respaldoService.eliminarAntiguos(diasRespaldos, minimoRespaldos);
            LOG.info("Respaldo automático creado: {}. Respaldos antiguos borrados: {}", nombre, borrados);
            registrar("respaldoDiario", "OK - " + nombre);
        } catch (Exception ex) {
            LOG.error("Falló el respaldo automático", ex);
            registrar("respaldoDiario", "ERROR - " + ex.getMessage());
        }
    }

    /** Cada 30 minutos: marca como pagados los pedidos que Mercado Pago ya aprobó. */
    @Scheduled(cron = "${app.mantenimiento.pagos-cron:0 */30 * * * *}")
    public void sincronizarPagos() {
        if (!mercadoPagoService.estaConfigurado()) {
            registrar("sincronizarPagos", "Omitida - Mercado Pago no configurado");
            return;
        }
        int actualizados = 0;
        for (VentaWeb venta : ventaWebRepository.findAll()) {
            try {
                if ("MercadoPago".equals(venta.getMetodoPagoWeb())
                        && !"Pagado".equals(venta.getEstadoPagoWeb())
                        && mercadoPagoService.tienePagoAprobado(venta)) {
                    MercadoPagoService.marcarComoPagado(venta);
                    ventaWebRepository.save(venta);
                    actualizados++;
                }
            } catch (Exception ex) {
                LOG.warn("No se pudo verificar el pago del pedido {}: {}",
                    venta.getIdVentaWeb(), ex.getMessage());
            }
        }
        if (actualizados > 0) {
            LOG.info("Sincronización de pagos: {} pedido(s) marcados como pagados", actualizados);
        }
        registrar("sincronizarPagos", "OK - " + actualizados + " actualizado(s)");
    }

    /** Cada día a las 8:00 a. m.: deja en el log un resumen del estado de la tienda. */
    @Scheduled(cron = "${app.mantenimiento.reporte-cron:0 0 8 * * *}")
    public void reporteDiario() {
        int pendientes = (int) metricas.pedidosPendientes();
        int stockBajo = (int) metricas.variacionesStockBajo();
        LOG.info("Reporte diario: {} pedido(s) pendientes, {} variación(es) con stock bajo",
            pendientes, stockBajo);
        if (stockBajo > 0) {
            LOG.warn("Hay {} variación(es) con {} unidades o menos: revisar reposición",
                stockBajo, MetricasNegocio.STOCK_BAJO);
        }
        registrar("reporteDiario", "OK - " + pendientes + " pendientes, " + stockBajo + " stock bajo");
    }

    public Map<String, String> getUltimasEjecuciones() {
        return Map.copyOf(ultimasEjecuciones);
    }

    private void registrar(String tarea, String resultado) {
        ultimasEjecuciones.put(tarea, LocalDateTime.now().format(
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) + " · " + resultado);
    }
}
