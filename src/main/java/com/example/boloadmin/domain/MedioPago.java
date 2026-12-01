package com.example.boloadmin.domain;

/**
 * Medios de pago aceptados por BoloAdmin (pregunta Q10 del SDD).
 *
 * Se mantiene una lista cerrada y explícita para que el formulario, la base de
 * datos y los reportes trabajen con los mismos valores. No se integran pasarelas
 * de pago reales porque están fuera del alcance del proyecto.
 */
public enum MedioPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    TRANSFERENCIA("Transferencia");

    private final String etiqueta;

    MedioPago(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
