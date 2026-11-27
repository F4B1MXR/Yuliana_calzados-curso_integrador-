package com.example.avance_n2.services;

import com.example.avance_n2.models.Carrito;
import com.example.avance_n2.models.DetalleCarrito;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.CarritoRepository;
import com.example.avance_n2.repository.DetalleCarritoRepository;
import com.example.avance_n2.repository.ProductoVariacionRepository;
import com.example.avance_n2.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarritoServiceTest {

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private DetalleCarritoRepository detalleRepository;

    @Mock
    private ProductoVariacionRepository variacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private CarritoService carritoService;

    @BeforeEach
    void setUp() {
        carritoService = new CarritoService(
            carritoRepository,
            detalleRepository,
            variacionRepository,
            usuarioRepository
        );
    }

    @Test
    void obtenerOCrearCarritoRetornaCarritoActivoExistente() {
        Carrito carrito = new Carrito();
        carrito.setIdCarrito(10);

        when(carritoRepository
            .findByUsuario_IdUsuarioAndEstadoCarrito(
                5,
                Carrito.EstadoCarrito.Activo
            ))
            .thenReturn(Optional.of(carrito));

        assertEquals(carrito, carritoService.obtenerOCrearCarrito(5));
    }

    @Test
    void obtenerOCrearCarritoCreaUnoSiNoExiste() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(5);

        when(carritoRepository
            .findByUsuario_IdUsuarioAndEstadoCarrito(
                5,
                Carrito.EstadoCarrito.Activo
            ))
            .thenReturn(Optional.empty());
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuario));
        when(carritoRepository.save(any(Carrito.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        Carrito carrito = carritoService.obtenerOCrearCarrito(5);

        assertEquals(usuario, carrito.getUsuario());
        assertEquals(Carrito.EstadoCarrito.Activo, carrito.getEstadoCarrito());
        verify(carritoRepository).save(carrito);
    }

    @Test
    void agregarProductoValidaCantidadMinima() {
        assertThrows(
            IllegalArgumentException.class,
            () -> carritoService.agregarProducto(
                5, 3, 0, "38", "Negro"
            )
        );
    }

    @Test
    void agregarProductoRechazaCombinacionInexistente() {
        when(variacionRepository
            .findByProducto_IdProductoAndTallaIgnoreCaseAndColorPvIgnoreCase(
                3,
                "38",
                "Negro"
            ))
            .thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(
            IllegalArgumentException.class,
            () -> carritoService.agregarProducto(
                5, 3, 1, "38", "Negro"
            )
        );

        assertEquals(
            "La talla y el color seleccionados no existen para este producto",
            error.getMessage()
        );
    }

    @Test
    void agregarProductoIncrementaDetalleExistenteYRespetaStock() {
        Producto producto = new Producto();
        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setIdVariacion(12);
        variacion.setProducto(producto);
        variacion.setStock(5);

        Carrito carrito = new Carrito();
        carrito.setIdCarrito(10);

        DetalleCarrito detalle = new DetalleCarrito();
        detalle.setIdDetalleCarrito(20);
        detalle.setCarrito(carrito);
        detalle.setVariacion(variacion);
        detalle.setCantidad(2);

        when(variacionRepository
            .findByProducto_IdProductoAndTallaIgnoreCaseAndColorPvIgnoreCase(
                3,
                "38",
                "Negro"
            ))
            .thenReturn(Optional.of(variacion));
        when(carritoRepository
            .findByUsuario_IdUsuarioAndEstadoCarrito(
                5,
                Carrito.EstadoCarrito.Activo
            ))
            .thenReturn(Optional.of(carrito));
        when(detalleRepository
            .findByCarrito_IdCarritoAndVariacion_IdVariacion(10, 12))
            .thenReturn(Optional.of(detalle));

        carritoService.agregarProducto(5, 3, 2, "38", "Negro");

        assertEquals(4, detalle.getCantidad());
        verify(detalleRepository).save(detalle);
    }

    @Test
    void actualizarCantidadRechazaDetalleDeOtroCarrito() {
        Carrito carritoActivo = new Carrito();
        carritoActivo.setIdCarrito(10);

        Carrito otroCarrito = new Carrito();
        otroCarrito.setIdCarrito(11);

        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setStock(5);

        DetalleCarrito detalle = new DetalleCarrito();
        detalle.setCarrito(otroCarrito);
        detalle.setVariacion(variacion);

        when(carritoRepository
            .findByUsuario_IdUsuarioAndEstadoCarrito(
                5,
                Carrito.EstadoCarrito.Activo
            ))
            .thenReturn(Optional.of(carritoActivo));
        when(detalleRepository.findById(20))
            .thenReturn(Optional.of(detalle));

        assertThrows(
            IllegalArgumentException.class,
            () -> carritoService.actualizarCantidad(5, 20, 2)
        );
    }

    @Test
    void calcularTotalSumaPrecioPorCantidad() {
        Producto producto = new Producto();
        producto.setPrecioProd(new BigDecimal("150.50"));

        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setProducto(producto);

        DetalleCarrito detalle1 = new DetalleCarrito();
        detalle1.setVariacion(variacion);
        detalle1.setCantidad(2);

        DetalleCarrito detalle2 = new DetalleCarrito();
        detalle2.setVariacion(variacion);
        detalle2.setCantidad(1);

        Carrito carrito = new Carrito();
        carrito.setIdCarrito(10);

        when(carritoRepository
            .findByUsuario_IdUsuarioAndEstadoCarrito(
                5,
                Carrito.EstadoCarrito.Activo
            ))
            .thenReturn(Optional.of(carrito));
        when(detalleRepository.findByCarrito_IdCarrito(10))
            .thenReturn(List.of(detalle1, detalle2));

        assertEquals(
            new BigDecimal("451.50"),
            carritoService.calcularTotal(5)
        );
    }
}
