package com.example.boloadmin.controller.dto;

import java.time.LocalDate;

/**
 * Fila agregada del reporte de ocupación por pista y fecha.
 * La fecha puede ser null en el resumen general por pista.
 */
public class OcupacionPistaFila {

    private final String pistaCodigo;
    private final String pistaEstado;
    private final LocalDate fecha;
    private final long totalReservas;
    private final long confirmadas;
    private final long enCurso;
    private final long finalizadas;
    private final long canceladas;

    public OcupacionPistaFila(String pistaCodigo, String pistaEstado, LocalDate fecha,
                              long totalReservas, long confirmadas, long enCurso,
                              long finalizadas, long canceladas) {
        this.pistaCodigo = pistaCodigo;
        this.pistaEstado = pistaEstado;
        this.fecha = fecha;
        this.totalReservas = totalReservas;
        this.confirmadas = confirmadas;
        this.enCurso = enCurso;
        this.finalizadas = finalizadas;
        this.canceladas = canceladas;
    }

    public String getPistaCodigo() {
        return pistaCodigo;
    }

    public String getPistaEstado() {
        return pistaEstado;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public long getTotalReservas() {
        return totalReservas;
    }

    public long getConfirmadas() {
        return confirmadas;
    }

    public long getEnCurso() {
        return enCurso;
    }

    public long getFinalizadas() {
        return finalizadas;
    }

    public long getCanceladas() {
        return canceladas;
    }
}
