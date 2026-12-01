package com.example.boloadmin.domain;

/**
 * Estados operativos de una pista.
 *
 * Se conservan MANTENIMIENTO y FUERA_DE_SERVICIO porque ambos aparecen en el
 * documento base; la distinción exacta entre ellos está pendiente de aclaración
 * (pregunta Q2 de la especificación SDD).
 */
public enum PistaEstado {
    DISPONIBLE("Disponible"),
    OCUPADA("Ocupada"),
    RESERVADA("Reservada"),
    MANTENIMIENTO("Mantenimiento"),
    FUERA_DE_SERVICIO("Fuera de servicio");

    private final String etiqueta;

    PistaEstado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Solo una pista disponible puede recibir una reserva o iniciar un turno. */
    public boolean esReservable() {
        return this == DISPONIBLE;
    }
}
