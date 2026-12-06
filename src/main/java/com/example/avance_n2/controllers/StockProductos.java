package com.example.avance_n2.controllers;

import com.example.avance_n2.models.ProductoVariacion;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Suma el stock de todas las tallas y colores de cada producto
final class StockProductos {

    // Desde esta cantidad hacia abajo se muestra "¡Últimas unidades!"
    static final int LIMITE_ULTIMAS_UNIDADES = 4;

    private StockProductos() {
    }

    static Map<Integer, Integer> porProducto(List<ProductoVariacion> variaciones) {
        Map<Integer, Integer> stock = new HashMap<>();
        for (ProductoVariacion variacion : variaciones) {
            stock.merge(
                    variacion.getProducto().getIdProducto(),
                    variacion.getStock(),
                    Integer::sum);
        }
        return stock;
    }
}
