package com.example.avance_n2.repository;

import com.example.avance_n2.models.Carrito;
import com.example.avance_n2.models.Categoria;
import com.example.avance_n2.models.Producto;
import com.example.avance_n2.models.ProductoVariacion;
import com.example.avance_n2.models.Usuario;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:repositorios;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = Replace.ANY)
class RepositorioQueriesTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ProductoVariacionRepository variacionRepository;

    @Test
    void usuarioRepositoryBuscaCorreoYDetectaExistencia() {
        Usuario usuario = new Usuario();
        usuario.setCorreoUsu("repositor@ejemplo.com");
        usuario.setContrasenaUsu("HashValido1");
        usuarioRepository.save(usuario);

        Optional<Usuario> encontrado =
            usuarioRepository.findByCorreoUsu("repositor@ejemplo.com");

        assertTrue(encontrado.isPresent());
        assertEquals(
            "repositor@ejemplo.com",
            encontrado.orElseThrow().getCorreoUsu()
        );
        assertTrue(
            usuarioRepository.existsByCorreoUsu("repositor@ejemplo.com")
        );
        assertFalse(
            usuarioRepository.existsByCorreoUsu("otro@ejemplo.com")
        );
    }

    @Test
    void carritoRepositoryEncuentraSoloElCarritoActivoDelUsuario() {
        Usuario usuario = new Usuario();
        usuario.setCorreoUsu("carrito@ejemplo.com");
        usuario.setContrasenaUsu("HashValido1");
        usuario = usuarioRepository.save(usuario);

        Carrito finalizado = new Carrito();
        finalizado.setUsuario(usuario);
        finalizado.setEstadoCarrito(Carrito.EstadoCarrito.Finalizado);
        carritoRepository.save(finalizado);

        Carrito activo = new Carrito();
        activo.setUsuario(usuario);
        activo.setEstadoCarrito(Carrito.EstadoCarrito.Activo);
        activo = carritoRepository.save(activo);

        Optional<Carrito> encontrado =
            carritoRepository.findByUsuario_IdUsuarioAndEstadoCarrito(
                usuario.getIdUsuario(),
                Carrito.EstadoCarrito.Activo
            );

        assertTrue(encontrado.isPresent());
        assertEquals(activo.getIdCarrito(), encontrado.orElseThrow().getIdCarrito());
    }

    @Test
    void variacionRepositoryBuscaCombinacionSinDistinguirMayusculas() {
        Categoria categoria = new Categoria();
        categoria.setNombreCat("Zapatos");
        categoria = categoriaRepository.save(categoria);

        Producto producto = new Producto();
        producto.setModeloProd("Modelo Test");
        producto.setPrecioProd(new BigDecimal("99.90"));
        producto.setCategoria(categoria);
        producto = productoRepository.save(producto);

        ProductoVariacion variacion = new ProductoVariacion();
        variacion.setProducto(producto);
        variacion.setTalla("38");
        variacion.setColorPv("Negro");
        variacion.setStock(4);
        variacionRepository.save(variacion);

        Optional<ProductoVariacion> encontrada =
            variacionRepository
                .findByProducto_IdProductoAndTallaIgnoreCaseAndColorPvIgnoreCase(
                    producto.getIdProducto(),
                    "38",
                    "NEGRO"
                );

        assertTrue(encontrada.isPresent());
        assertEquals(4, encontrada.orElseThrow().getStock());
    }
}
