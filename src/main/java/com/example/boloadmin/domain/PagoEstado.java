package com.example.boloadmin.domain;

/**
 * Estado de confirmación de un pago o abono.
 *
 * Todo pago registrado desde el formulario nace como {@code PAGADO}. El cajero
 * o el administrador general pueden marcarlo como {@code PENDIENTE} cuando el
 * cobro aún no se ha confirmado, o volver a {@code PAGADO} cuando se confirma.
 * Solo los pagos {@code PAGADO} suman al total abonado de la reserva.
 */
public enum PagoEstado {
    PENDIENTE("Pendiente"),
    PAGADO("Pagado");

    private final String etiqueta;

    PagoEstado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
