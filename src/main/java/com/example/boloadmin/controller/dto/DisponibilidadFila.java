package com.example.boloadmin.controller.dto;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.Reserva;

/** Resultado de la consulta de disponibilidad para una pista e intervalo. */
public class DisponibilidadFila {

    private final Pista pista;
    private final boolean disponible;
    private final String estado;
    private final String detalle;
    private final Reserva reserva;

    public DisponibilidadFila(Pista pista, boolean disponible, String estado,
                              String detalle, Reserva reserva) {
        this.pista = pista;
        this.disponible = disponible;
        this.estado = estado;
        this.detalle = detalle;
        this.reserva = reserva;
    }

    public Pista getPista() {
        return pista;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public String getEstado() {
        return estado;
    }

    public String getDetalle() {
        return detalle;
    }

    public Reserva getReserva() {
        return reserva;
    }
}
