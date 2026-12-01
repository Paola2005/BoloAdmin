package com.example.boloadmin.controller.dto;

import com.example.boloadmin.domain.MedioPago;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Formulario de registro de pagos y abonos.
 *
 * La validación se declara aquí para que el formulario y el controlador usen
 * exactamente las mismas reglas: reserva obligatoria, valor mayor que cero y
 * medio de pago obligatorio.
 */
public class PagoForm {

    @NotNull(message = "Selecciona una reserva")
    private Long reservaId;

    @NotNull(message = "Indica el valor del pago")
    @DecimalMin(value = "0.01", message = "El valor del pago debe ser mayor que cero")
    @Digits(integer = 10, fraction = 2,
            message = "El valor debe tener máximo 10 enteros y 2 decimales")
    private BigDecimal valor;

    @NotNull(message = "Selecciona un medio de pago")
    private MedioPago medioPago;

    public Long getReservaId() {
        return reservaId;
    }

    public void setReservaId(Long reservaId) {
        this.reservaId = reservaId;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public MedioPago getMedioPago() {
        return medioPago;
    }

    public void setMedioPago(MedioPago medioPago) {
        this.medioPago = medioPago;
    }
}
