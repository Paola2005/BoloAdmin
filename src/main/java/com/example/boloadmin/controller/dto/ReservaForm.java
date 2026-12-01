package com.example.boloadmin.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Datos enviados por el cliente para crear una reserva.
 * La duración y la hora de fin se calculan en el controlador desde la tarifa JPA.
 */
public class ReservaForm {

    @NotNull(message = "Selecciona una pista")
    private Long pistaId;

    @NotNull(message = "Selecciona una tarifa")
    private Long tarifaId;

    @NotNull(message = "Selecciona una fecha")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotBlank(message = "Selecciona un horario")
    private String horaInicio;

    public Long getPistaId() {
        return pistaId;
    }

    public void setPistaId(Long pistaId) {
        this.pistaId = pistaId;
    }

    public Long getTarifaId() {
        return tarifaId;
    }

    public void setTarifaId(Long tarifaId) {
        this.tarifaId = tarifaId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(String horaInicio) {
        this.horaInicio = horaInicio == null ? null : horaInicio.trim();
    }
}
