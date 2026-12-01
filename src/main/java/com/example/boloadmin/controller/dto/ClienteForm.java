package com.example.boloadmin.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * Alta y edición de clientes desde recepción.
 * Nombre y teléfono son obligatorios; el correo es opcional pero válido y
 * único cuando se informa (decisión Q3 documentada en docs/sprint-2).
 */
public class ClienteForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
    private String nombre;

    @NotBlank(message = "El teléfono es obligatorio")
    @Size(max = 30, message = "El teléfono no puede superar 30 caracteres")
    private String telefono;

    @Email(message = "El correo debe tener un formato válido")
    @Size(max = 180, message = "El correo no puede superar 180 caracteres")
    private String correo;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.trim();
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono == null ? null : telefono.trim();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            this.correo = null;
        } else {
            this.correo = correo.trim().toLowerCase(Locale.ROOT);
        }
    }
}
