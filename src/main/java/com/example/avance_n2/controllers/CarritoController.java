package com.example.avance_n2.controllers;

import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.ZonaEnvio;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.ZonaEnvioRepository;
import com.example.avance_n2.services.MercadoPagoService;
import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador de las vistas del carrito y del checkout (datos de envío y pago).
 */
@Controller 
public class CarritoController {

    private final ClienteRepository clienteRepository;
    private final ZonaEnvioRepository zonaEnvioRepository;
    private final MercadoPagoService mercadoPagoService;

    public CarritoController(
            ClienteRepository clienteRepository,
            ZonaEnvioRepository zonaEnvioRepository,
            MercadoPagoService mercadoPagoService) {
        this.clienteRepository = clienteRepository;
        this.zonaEnvioRepository = zonaEnvioRepository;
        this.mercadoPagoService = mercadoPagoService;
    }
    
    @GetMapping("/carrito")
    public String carrito(){
        return "carrito";
    }

    @GetMapping("/checkout")
    public String checkout(HttpSession session, Model model){
        SesionUsuario usuario =
            (SesionUsuario) session.getAttribute("usuarioSesion");
        boolean clienteRegistrado = usuario != null
            && "Cliente".equals(usuario.getRol());

        model.addAttribute("clienteRegistrado", clienteRegistrado);
        model.addAttribute("mercadoPagoActivo", mercadoPagoService.estaConfigurado());

        // Distritos con delivery y su precio, leídos de la BD
        List<ZonaEnvio> zonas =
            zonaEnvioRepository.findByActivoTrueOrderByCiudadAscDistritoAsc();
        model.addAttribute("zonasEnvio", zonas);
        model.addAttribute(
            "ciudadesEnvio",
            zonas.stream()
                .map(ZonaEnvio::getCiudad)
                .distinct()
                // Lima y Trujillo primero, luego las demás regiones
                .sorted(java.util.Comparator
                    .comparingInt((String c) -> c.equals("Lima") ? 0 : c.equals("Trujillo") ? 1 : 2)
                    .thenComparing(java.text.Collator.getInstance(new java.util.Locale("es", "PE"))))
                .toList()
        );
        model.addAttribute(
            "checkoutIdUsuario",
            usuario == null ? "" : usuario.getIdUsuario()
        );

        if (clienteRegistrado) {
            Cliente cliente = clienteRepository.findById(usuario.getIdUsuario())
                .orElseThrow(() ->
                    new IllegalStateException(
                        "La cuenta no tiene un perfil de cliente registrado"
                    )
                );
            String nombreCompleto = cliente.getNombreCli();
            if (cliente.getApellidoCli() != null
                    && !cliente.getApellidoCli().isBlank()) {
                nombreCompleto += " " + cliente.getApellidoCli().trim();
            }

            model.addAttribute("checkoutNombre", nombreCompleto);
            model.addAttribute("checkoutTelefono", cliente.getTelefonoCli());
            model.addAttribute("checkoutDireccion", cliente.getDireccionCli());
            model.addAttribute(
                "checkoutCorreo",
                cliente.getUsuario().getCorreoUsu()
            );
        }

        return "checkout";
    }

    @GetMapping("/confirmacion")
    public String confirmacion(){
        return "confirmacion";
    }
}