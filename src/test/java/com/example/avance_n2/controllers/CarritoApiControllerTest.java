package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Carrito;
import com.example.avance_n2.models.DetalleCarrito;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.services.CarritoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CarritoApiControllerTest {

    @Mock
    private CarritoService carritoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(new CarritoApiController(carritoService))
            .build();
    }

    @Test
    void listarRetornaDatosDelDetalle() throws Exception {
        Producto producto = new Producto();
        producto.setIdProducto(3);
        producto.setModeloProd("Modelo Uno");
        producto.setImagenProd("/uploads/productos/modelo.jpg");
        producto.setPrecioProd(new BigDecimal("100.00"));

        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setIdVariacion(12);
        variacion.setProducto(producto);
        variacion.setTalla("38");
        variacion.setColorPv("Negro");

        DetalleCarrito detalle = new DetalleCarrito();
        detalle.setIdDetalleCarrito(20);
        detalle.setVariacion(variacion);
        detalle.setCantidad(2);

        when(carritoService.listarDetalles(5))
            .thenReturn(List.of(detalle));

        mockMvc.perform(get("/api/carrito/5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].idDetalle").value(20))
            .andExpect(jsonPath("$[0].modelo").value("Modelo Uno"))
            .andExpect(jsonPath("$[0].cantidad").value(2))
            .andExpect(jsonPath("$[0].subtotal").value(200.00));
    }

    @Test
    void agregarRetornaConfirmacion() throws Exception {
        Carrito carrito = new Carrito();
        carrito.setIdCarrito(10);

        when(carritoService.agregarProducto(
            5, 3, 2, "38", "Negro"
        )).thenReturn(carrito);

        mockMvc.perform(post("/api/carrito/5/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "idProducto": 3,
                      "cantidad": 2,
                      "talla": "38",
                      "color": "Negro"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.idCarrito").value(10))
            .andExpect(jsonPath("$.mensaje")
                .value("Producto agregado al carrito"));
    }

    @Test
    void totalRetornaMontoCalculado() throws Exception {
        when(carritoService.calcularTotal(5))
            .thenReturn(new BigDecimal("250.50"));

        mockMvc.perform(get("/api/carrito/5/total"))
            .andExpect(status().isOk())
            .andExpect(content().string("250.50"));
    }

    @Test
    void actualizarRetornaMensaje() throws Exception {
        mockMvc.perform(put("/api/carrito/5/productos/20")
                .param("cantidad", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mensaje")
                .value("Cantidad actualizada correctamente"));

        verify(carritoService).actualizarCantidad(5, 20, 3);
    }

    @Test
    void eliminarRetornaMensaje() throws Exception {
        mockMvc.perform(delete("/api/carrito/5/productos/20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mensaje")
                .value("Producto eliminado del carrito"));

        verify(carritoService).eliminarProducto(5, 20);
    }
}
