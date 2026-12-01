package com.example.boloadmin.controller.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulario de creación y modificación de reservas desde recepción.
 * A diferencia del portal del cliente, la hora de fin se informa
 * explícitamente para poder registrar franjas como 15:30–16:30.
 */
public class ReservaAdminForm {

    @NotNull(message = "Selecciona un cliente")
    private Long clienteId;

    @NotNull(message = "Selecciona una pista")
    private Long pistaId;

    @NotNull(message = "Selecciona una tarifa")
    private Long tarifaId;

    @NotNull(message = "Selecciona una fecha")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotBlank(message = "Indica la hora de inicio")
    private String horaInicio;

    @NotBlank(message = "Indica la hora de finalización")
    private String horaFin;

    @NotNull(message = "Indica la cantidad de jugadores")
    @Min(value = 1, message = "Debe haber al menos 1 jugador")
    private Integer jugadores = 1;

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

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

    public String getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(String horaFin) {
        this.horaFin = horaFin == null ? null : horaFin.trim();
    }

    public Integer getJugadores() {
        return jugadores;
    }

    public void setJugadores(Integer jugadores) {
        this.jugadores = jugadores;
    }
}
