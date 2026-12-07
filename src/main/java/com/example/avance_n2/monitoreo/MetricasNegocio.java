package com.example.avance_n2.monitoreo;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Metrics;
import io.micrometer.core.instrument.binder.MeterBinder;

import org.springframework.stereotype.Component;

import com.example.avance_n2.models.Producto;
import com.example.avance_n2.repository.ProductoRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.VentaWebRepository;

/**
 * Métricas propias del negocio (monitoreo). Se ven en /actuator/metrics,
 * /actuator/prometheus y en el panel "Monitoreo" del administrador.
 *
 * <p>Contadores (eventos): logins correctos y fallidos, pedidos web creados,
 * pagos aprobados, respaldos creados. Indicadores (valores actuales):
 * productos activos, pedidos pendientes y variaciones con stock bajo.</p>
 */
@Component
public class MetricasNegocio implements MeterBinder {

    public static final String LOGIN_CORRECTO = "yuliana.login.correctos";
    public static final String LOGIN_FALLIDO = "yuliana.login.fallidos";
    public static final String PEDIDOS_WEB = "yuliana.pedidos.web.creados";
    public static final String PAGOS_APROBADOS = "yuliana.pagos.aprobados";
    public static final String RESPALDOS = "yuliana.respaldos.creados";
    public static final int STOCK_BAJO = 4;

    private final ProductoRepository productoRepository;
    private final VentaWebRepository ventaWebRepository;
    private final ProductoVariacionRepository variacionRepository;

    public MetricasNegocio(ProductoRepository productoRepository,
            VentaWebRepository ventaWebRepository,
            ProductoVariacionRepository variacionRepository) {
        this.productoRepository = productoRepository;
        this.ventaWebRepository = ventaWebRepository;
        this.variacionRepository = variacionRepository;
    }

    /** Suma 1 al contador indicado (se puede llamar desde cualquier clase). */
    public static void contar(String nombre) {
        Metrics.counter(nombre).increment();
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("yuliana.productos.activos", this, m -> m.productosActivos())
            .description("Productos activos en la tienda").register(registry);
        Gauge.builder("yuliana.pedidos.pendientes", this, m -> m.pedidosPendientes())
            .description("Pedidos web en estado Pendiente").register(registry);
        Gauge.builder("yuliana.stock.bajo", this, m -> m.variacionesStockBajo())
            .description("Variaciones con " + STOCK_BAJO + " unidades o menos").register(registry);
        for (String nombre : new String[] {LOGIN_CORRECTO, LOGIN_FALLIDO, PEDIDOS_WEB,
                PAGOS_APROBADOS, RESPALDOS}) {
            registry.counter(nombre);
        }
    }

    public double productosActivos() {
        return productoRepository.findByEstadoProdOrderByModeloProdAsc(
            Producto.EstadoProducto.Activo).size();
    }

    public double pedidosPendientes() {
        return ventaWebRepository.findAll().stream()
            .filter(v -> "Pendiente".equals(v.getEstadoVentWeb())).count();
    }

    public double variacionesStockBajo() {
        return variacionRepository.findAll().stream()
            .filter(v -> v.getStock() != null && v.getStock() <= STOCK_BAJO).count();
    }
}
