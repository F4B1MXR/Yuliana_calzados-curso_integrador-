package com.example.avance_n2.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;


/**
 * Distrito al que se hace delivery y su precio de envío
 */
@Entity
@Table(name = "zona_envio")
public class ZonaEnvio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_zona")
    private Integer idZona;

    @NotBlank(message = "La ciudad es obligatoria")
    @Size(max = 30, message = "La ciudad no puede superar los 30 caracteres")
    @Column(name = "ciudad_zona", nullable = false, length = 30)
    private String ciudad;

    @NotBlank(message = "El distrito es obligatorio")
    @Size(max = 80, message = "El distrito no puede superar los 80 caracteres")
    @Column(name = "distrito_zona", nullable = false, length = 80)
    private String distrito;

    @NotNull(message = "El precio de envío es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio de envío no puede ser negativo")
    @Column(name = "precio_envio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioEnvio;

    @Column(name = "activo_zona", nullable = false)
    private boolean activo = true;

    public Integer getIdZona() {
        return idZona;
    }

    public void setIdZona(Integer idZona) {
        this.idZona = idZona;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDistrito() {
        return distrito;
    }

    public void setDistrito(String distrito) {
        this.distrito = distrito;
    }

    public BigDecimal getPrecioEnvio() {
        return precioEnvio;
    }

    public void setPrecioEnvio(BigDecimal precioEnvio) {
        this.precioEnvio = precioEnvio;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
