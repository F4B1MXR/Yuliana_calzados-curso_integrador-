package com.example.avance_n2.controllers;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.avance_n2.services.RespaldoService;

import jakarta.servlet.http.HttpServletRequest;

// Sección "Respaldos" del administrador: copias de seguridad de la base de datos
@Controller
@RequestMapping("/admin/respaldos")
public class RespaldoController {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");
    private static final String VOLVER = "redirect:/admin/respaldos";

    private final RespaldoService respaldoService;

    public RespaldoController(RespaldoService respaldoService) {
        this.respaldoService = respaldoService;
    }

    @GetMapping
    public String listar(Model model) throws IOException {
        model.addAttribute("respaldos", respaldoService.listar());
        return "respaldos/lista";
    }

    @PostMapping("/crear")
    public String crear(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            String nombre = respaldoService.crear();
            SEGURIDAD.info("Respaldo creado: {} por {}", nombre, request.getRemoteUser());
            redirectAttributes.addFlashAttribute("exito", "Respaldo creado exitosamente.");
        } catch (Exception ex) {
            SEGURIDAD.error("No se pudo crear el respaldo", ex);
            redirectAttributes.addFlashAttribute("error",
                "No se pudo crear el respaldo. Revisa la conexión con la base de datos.");
        }
        return VOLVER;
    }

    @GetMapping("/{nombre}/descargar")
    public ResponseEntity<Resource> descargar(@PathVariable String nombre, HttpServletRequest request) {
        Path archivo;
        try {
            archivo = respaldoService.archivo(nombre);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
        SEGURIDAD.info("Respaldo descargado: {} por {}", nombre, request.getRemoteUser());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(nombre).build().toString())
            .contentType(MediaType.parseMediaType("application/sql"))
            .body(new FileSystemResource(archivo));
    }

    @PostMapping("/{nombre}/restaurar")
    public String restaurar(@PathVariable String nombre, HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            respaldoService.restaurar(nombre);
            SEGURIDAD.warn("Respaldo restaurado: {} por {}", nombre, request.getRemoteUser());
            redirectAttributes.addFlashAttribute("exito",
                "Respaldo restaurado exitosamente. Los datos volvieron a como estaban en esa fecha.");
        } catch (Exception ex) {
            SEGURIDAD.error("No se pudo restaurar el respaldo " + nombre, ex);
            redirectAttributes.addFlashAttribute("error",
                "No se pudo restaurar el respaldo. No se cambió ningún dato.");
        }
        return VOLVER;
    }

    @PostMapping("/{nombre}/eliminar")
    public String eliminar(@PathVariable String nombre, HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            respaldoService.eliminar(nombre);
            SEGURIDAD.info("Respaldo eliminado: {} por {}", nombre, request.getRemoteUser());
            redirectAttributes.addFlashAttribute("exito", "Respaldo eliminado.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar el respaldo.");
        }
        return VOLVER;
    }
}
