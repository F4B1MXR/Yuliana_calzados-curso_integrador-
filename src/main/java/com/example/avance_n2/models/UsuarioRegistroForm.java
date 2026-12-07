package com.example.avance_n2.models;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Modelo UsuarioRegistroForm: entidad o formulario de la capa de datos (MVC - Modelo).
 */
public class UsuarioRegistroForm {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
    private String correoUsu;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 255,
        message = "La contraseña debe tener entre 8 y 255 caracteres")
    @Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d).+$",
        message = "La contraseña debe incluir al menos una mayúscula y un número")
    private String contrasenaUsu;

    @NotNull(message = "El estado es obligatorio")
    private Usuario.EstadoUsuario estadoUsu;

    @NotBlank(message = "Selecciona si el usuario será cliente o trabajador")
    private String tipoPerfil;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100,
        message = "El apellido no puede superar los 100 caracteres")
    private String apellido;

    @NotBlank(message = "El teléfono es obligatorio")
    @Size(max = 9, message = "El teléfono no puede superar los 9 caracteres")
    private String telefono;

    private String cargo;

    public String getCorreoUsu() {
        return correoUsu;
    }

    public void setCorreoUsu(String correoUsu) {
        this.correoUsu = correoUsu;
    }

    public String getContrasenaUsu() {
        return contrasenaUsu;
    }

    public void setContrasenaUsu(String contrasenaUsu) {
        this.contrasenaUsu = contrasenaUsu;
    }

    public Usuario.EstadoUsuario getEstadoUsu() {
        return estadoUsu;
    }

    public void setEstadoUsu(Usuario.EstadoUsuario estadoUsu) {
        this.estadoUsu = estadoUsu;
    }

    public String getTipoPerfil() {
        return tipoPerfil;
    }

    public void setTipoPerfil(String tipoPerfil) {
        this.tipoPerfil = tipoPerfil;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }
}
