package com.example.avance_n2.controllers;

import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.VentaWeb;
import com.example.avance_n2.repository.CategoriaRepository;
import com.example.avance_n2.repository.ProductoRepository;
import com.example.avance_n2.repository.UsuarioRepository;
import com.example.avance_n2.repository.VentaFisicaRepository;
import com.example.avance_n2.repository.VentaWebRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private VentaFisicaRepository ventaFisicaRepository;

    @Mock
    private VentaWebRepository ventaWebRepository;

    @Test
    void dashboardIncluyePedidosPendientesYEnPreparacion() {
        VentaWeb pedido = new VentaWeb();
        pedido.setIdVentaWeb(21);
        List<VentaWeb> pedidos = List.of(pedido);
        when(ventaWebRepository
                .findTop5ByEstadoVentWebInOrderByFechaVentWebAsc(
                        List.of("Pendiente", "En preparación")
                ))
                .thenReturn(pedidos);

        AdminController controller = new AdminController(
                productoRepository,
                categoriaRepository,
                usuarioRepository,
                ventaFisicaRepository,
                ventaWebRepository
        );
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioSesion",
                new SesionUsuario(
                        1,
                        "admin@ejemplo.com",
                        "Admin",
                        "Administrador"
                )
        );
        ExtendedModelMap model = new ExtendedModelMap();

        String vista = controller.dashboard(session, model);

        assertEquals("admin/dashboard", vista);
        assertSame(pedidos, model.get("pedidosPendientes"));
        verify(ventaWebRepository)
                .findTop5ByEstadoVentWebInOrderByFechaVentWebAsc(
                        List.of("Pendiente", "En preparación")
                );
    }
}
