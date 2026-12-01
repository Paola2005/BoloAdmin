package com.example.boloadmin.domain;

import java.util.List;

/**
 * Estados de una reserva.
 *
 * Una reserva cancelada o finalizada conserva su historial pero libera el
 * bloque horario: el controlador deja {@code slotKey} en null. MySQL permite
 * múltiples valores NULL en una columna UNIQUE, de modo que el bloque puede
 * volver a reservarse sin perder el registro anterior.
 */
public enum ReservaEstado {
    CONFIRMADA("Confirmada"),
    EN_CURSO("En curso"),
    CANCELADA("Cancelada"),
    FINALIZADA("Finalizada");

    private final String etiqueta;

    ReservaEstado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Estados que ocupan realmente una franja de la pista. */
    public boolean esActiva() {
        return this == CONFIRMADA || this == EN_CURSO;
    }

    /** Solo una reserva confirmada todavía puede modificarse o cancelarse. */
    public boolean esVigente() {
        return this == CONFIRMADA;
    }

    public static List<ReservaEstado> activas() {
        return List.of(CONFIRMADA, EN_CURSO);
    }
}
