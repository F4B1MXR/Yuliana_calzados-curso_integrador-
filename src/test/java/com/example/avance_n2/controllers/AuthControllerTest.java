package com.example.avance_n2.controllers;

import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.services.AuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver =
            new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
            .standaloneSetup(new AuthController(authService))
            .setViewResolvers(viewResolver)
            .build();
    }

    @Test
    void loginSinSesionRetornaVistaLogin() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(view().name("login"));
    }

    @Test
    void loginAutenticadoComoClienteRedirigeAIndex() throws Exception {
        SesionUsuario sesion = new SesionUsuario(
            42,
            "cliente@ejemplo.com",
            "Ana Torres",
            "Cliente"
        );
        when(authService.autenticar(
            "cliente@ejemplo.com",
            "claveSegura"
        )).thenReturn(sesion);

        mockMvc.perform(post("/login")
                .param("correoUsu", "cliente@ejemplo.com")
                .param("contrasenaUsu", "claveSegura"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/index"));

        verify(authService).autenticar(
            "cliente@ejemplo.com",
            "claveSegura"
        );
    }

    @Test
    void loginAutenticadoComoVendedorRedirigeAVentas() throws Exception {
        SesionUsuario sesion = new SesionUsuario(
            7,
            "vendedor@ejemplo.com",
            "Luis Perez",
            "Vendedor"
        );
        when(authService.autenticar(
            "vendedor@ejemplo.com",
            "claveSegura"
        )).thenReturn(sesion);

        mockMvc.perform(post("/login")
                .param("correoUsu", "vendedor@ejemplo.com")
                .param("contrasenaUsu", "claveSegura"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/ventas-fisicas"));
    }

    @Test
    void loginFallidoRedirigeConError() throws Exception {
        when(authService.autenticar(
            "nadie@ejemplo.com",
            "incorrecta"
        )).thenReturn(null);

        mockMvc.perform(post("/login")
                .param("correoUsu", "nadie@ejemplo.com")
                .param("contrasenaUsu", "incorrecta"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void logoutInvalidaSesion() throws Exception {
        mockMvc.perform(get("/logout").sessionAttr(
            "usuarioSesion",
            new SesionUsuario(
                1,
                "cliente@ejemplo.com",
                "Ana",
                "Cliente"
            )
        ))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void registroIniciaSesionYLlevaALaColeccion() throws Exception {
        SesionUsuario nuevo = new SesionUsuario(
            25, "ana@correo.com", "Ana Perez", "Cliente");
        when(authService.registrarCliente(any())).thenReturn(nuevo);

        mockMvc.perform(post("/registro")
                .param("correo", "ana@correo.com")
                .param("contrasena", "Clave1234")
                .param("nombre", "Ana")
                .param("apellido", "Perez")
                .param("telefono", "987654321"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/coleccion?bienvenida"))
            .andExpect(request().sessionAttribute("usuarioSesion", nuevo));
    }
}
