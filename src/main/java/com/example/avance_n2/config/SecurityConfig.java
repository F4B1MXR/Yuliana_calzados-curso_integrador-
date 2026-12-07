package com.example.avance_n2.config;

import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.monitoreo.MetricasNegocio;
import com.example.avance_n2.services.AuthService;
import com.example.avance_n2.services.IntentosLoginService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import jakarta.servlet.http.HttpSession;

/**
 * Configuración de Spring Security: permisos por rol (Cliente, Vendedor, Administrador), inicio de sesión, bloqueo por intentos fallidos y registro de eventos de seguridad.
 */
@Configuration
public class SecurityConfig {

    // Registro de eventos de seguridad (OWASP A09)
    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationSuccessHandler authenticationSuccessHandler,
            IntentosLoginService intentosLoginService)
            throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/index", "/login", "/registro", "/recuperar-contrasena",
                    "/coleccion", "/carrito", "/contacto", "/contacto/gracias",
                    "/css/**", "/js/**", "/img/**", "/data/**", "/manuales/manual-cliente.pdf",
                    "/uploads/**", "/webjars/**", "/error"
                ).permitAll()
                // Monitoreo: el estado de salud es público (para herramientas externas);
                // métricas y demás endpoints de Actuator, solo el administrador.
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/actuator/**").hasRole("Administrador")
                .requestMatchers("/manuales/manual-vendedor.pdf").hasAnyRole("Vendedor", "Administrador")
                .requestMatchers("/manuales/manual-administrador.pdf").hasRole("Administrador")
                .requestMatchers("/mi-perfil/**", "/pagos/**").hasRole("Cliente")
                .requestMatchers("/ventas-web/comprar/**")
                    .hasRole("Cliente")
                .requestMatchers("/admin/**", "/usuarios/**",
                    "/trabajadores/**", "/clientes/**", "/productos/**",
                    "/categorias/**", "/variaciones/**",
                    "/ventas-web/**", "/detalles-ventas-web/**")
                    .hasRole("Administrador")
                .requestMatchers("/cajas/**")
                    .hasAnyRole("Vendedor", "Administrador")
                .requestMatchers("/ventas-fisicas/**",
                    "/detalles-ventas-fisicas/**")
                    .hasRole("Vendedor")
                .requestMatchers("/api/carrito/**", "/checkout",
                    "/confirmacion")
                    .authenticated()
                .anyRequest().authenticated()
            )
            .exceptionHandling(exception -> exception
                .accessDeniedHandler((request, response, denied) -> {
                    SEGURIDAD.warn("Acceso denegado: usuario={} ruta={} ip={}",
                        request.getRemoteUser(), request.getRequestURI(),
                        request.getRemoteAddr());
                    response.sendRedirect(request.getContextPath() + "/index");
                })
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("correoUsu")
                .passwordParameter("contrasenaUsu")
                .successHandler(authenticationSuccessHandler)
                .failureHandler((request, response, exception) -> {
                    String correo = request.getParameter("correoUsu");
                    String ip = request.getRemoteAddr();
                    if (intentosLoginService.estaBloqueado(correo)) {
                        SEGURIDAD.warn("Login rechazado, cuenta bloqueada: correo={} ip={}", correo, ip);
                        response.sendRedirect(request.getContextPath() + "/login?bloqueado");
                        return;
                    }
                    boolean seBloqueo = intentosLoginService.registrarFallo(correo);
                    SEGURIDAD.warn("Login fallido: correo={} ip={}", correo, ip);
                    MetricasNegocio.contar(MetricasNegocio.LOGIN_FALLIDO);
                    if (seBloqueo) {
                        SEGURIDAD.warn("Cuenta bloqueada {} minutos por {} intentos fallidos: correo={} ip={}",
                            IntentosLoginService.TIEMPO_BLOQUEO.toMinutes(),
                            IntentosLoginService.MAX_INTENTOS, correo, ip);
                        response.sendRedirect(request.getContextPath() + "/login?bloqueado");
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/login?error");
                })
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler((request, response, authentication) -> {
                    if (authentication != null) {
                        SEGURIDAD.info("Logout: correo={}", authentication.getName());
                    }
                })
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .logoutSuccessUrl("/login?logout")
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler(
            AuthService authService,
            IntentosLoginService intentosLoginService) {
        return (request, response, authentication) -> {
            String correo = authentication.getName();
            intentosLoginService.registrarExito(correo);
            SEGURIDAD.info("Login correcto: correo={} ip={}", correo, request.getRemoteAddr());
            MetricasNegocio.contar(MetricasNegocio.LOGIN_CORRECTO);
            SesionUsuario usuario =
                authService.obtenerSesionUsuario(correo);
            HttpSession session = request.getSession();

            if (usuario == null) {
                session.invalidate();
                response.sendRedirect("/login?error");
                return;
            }

            session.setAttribute("usuarioSesion", usuario);

            if ("Administrador".equals(usuario.getRol())) {
                response.sendRedirect("/admin");
            } else if ("Vendedor".equals(usuario.getRol())) {
                response.sendRedirect("/ventas-fisicas");
            } else {
                response.sendRedirect("/index");
            }
        };
    }
}
