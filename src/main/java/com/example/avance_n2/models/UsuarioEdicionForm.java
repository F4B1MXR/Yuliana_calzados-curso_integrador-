package com.example.avance_n2.models;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Modelo UsuarioEdicionForm: entidad o formulario de la capa de datos (MVC - Modelo).
 */
public class UsuarioEdicionForm {

    @NotNull(message = "No se encontró el usuario que deseas editar")
    private Integer idUsuario;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
    private String correoUsu;

    @Size(max = 255,
        message = "La contraseña no puede superar los 255 caracteres")
    @Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d).+$",
        message = "La contraseña debe incluir al menos una mayúscula y un número")
    private String contrasenaUsu;

    @NotNull(message = "El estado es obligatorio")
    private Usuario.EstadoUsuario estadoUsu;

    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @Size(max = 100,
        message = "El apellido no puede superar los 100 caracteres")
    private String apellido;

    @Size(max = 9, message = "El teléfono no puede superar los 9 caracteres")
    private String telefono;

    private String tipoPerfil;
    private String cargo;

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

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

    public String getTipoPerfil() {
        return tipoPerfil;
    }

    public void setTipoPerfil(String tipoPerfil) {
        this.tipoPerfil = tipoPerfil;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }
}
