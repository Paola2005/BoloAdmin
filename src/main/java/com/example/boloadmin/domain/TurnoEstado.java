package com.example.boloadmin.domain;

/** Estados de un turno de juego. */
public enum TurnoEstado {
    EN_CURSO("En curso"),
    FINALIZADO("Finalizado");

    private final String etiqueta;

    TurnoEstado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
