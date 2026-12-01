package com.example.boloadmin.controller.dto;

import com.example.boloadmin.domain.Reserva;
import java.math.BigDecimal;

/**
 * Fila del reporte de reservas: reúne la reserva y el estado de pago calculado
 * con los pagos realmente registrados.
 */
public class ReporteReservaFila {

    private final Reserva reserva;
    private final BigDecimal total;
    private final BigDecimal pagado;
    private final BigDecimal saldo;
    private final String estadoPago;

    public ReporteReservaFila(Reserva reserva, BigDecimal total,
                              BigDecimal pagado, BigDecimal saldo,
                              String estadoPago) {
        this.reserva = reserva;
        this.total = total;
        this.pagado = pagado;
        this.saldo = saldo;
        this.estadoPago = estadoPago;
    }

    public Reserva getReserva() {
        return reserva;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getPagado() {
        return pagado;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public String getEstadoPago() {
        return estadoPago;
    }
}
