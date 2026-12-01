package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.OcupacionPistaFila;
import com.example.boloadmin.controller.dto.ReporteReservaFila;
import com.example.boloadmin.domain.Pago;
import com.example.boloadmin.domain.PagoEstado;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.repository.PagoRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Reportes de ingresos, reservas y ocupación (SDD-15, SDD-16 y SDD-24).
 *
 * Todos los indicadores se calculan con los pagos y reservas realmente
 * persistidos. Las fechas se reciben con @DateTimeFormat y las consultas de
 * repositorio usan parámetros nombrados.
 */
@Controller
@RequestMapping("/reportes")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','GERENTE')")
public class ReporteController {

    private static final DateTimeFormatter FORMATO_FECHA_PAGO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;
    private final PistaRepository pistaRepository;

    public ReporteController(PagoRepository pagoRepository,
                             ReservaRepository reservaRepository,
                             PistaRepository pistaRepository) {
        this.pagoRepository = pagoRepository;
        this.reservaRepository = reservaRepository;
        this.pistaRepository = pistaRepository;
    }

    @GetMapping("/ingresos")
    public String ingresos(
            @RequestParam(name = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        LocalDate inicio = desde != null ? desde
                : (hasta != null ? LocalDate.of(1900, 1, 1) : null);
        LocalDate fin = hasta != null ? hasta
                : (desde != null ? LocalDate.of(2100, 12, 31) : null);
        List<Pago> pagos;
        BigDecimal total;

        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            model.addAttribute("error", "La fecha inicial no puede ser posterior a la fecha final.");
            pagos = List.of();
            total = BigDecimal.ZERO;
        } else if (inicio == null) {
            pagos = pagoRepository.findAllByOrderByFechaPagoDesc();
            total = nz(pagoRepository.totalGeneral(PagoEstado.PAGADO));
        } else {
            LocalDateTime desdeInstante = inicio.atStartOfDay();
            LocalDateTime hastaInstante = fin.plusDays(1).atStartOfDay();
            pagos = pagoRepository.findEntre(desdeInstante, hastaInstante);
            total = nz(pagoRepository.totalEntre(desdeInstante, hastaInstante, PagoEstado.PAGADO));
        }

        model.addAttribute("pagos", pagos);
        model.addAttribute("fechasPago", fechasPago(pagos));
        model.addAttribute("totalIngresos", total);
        model.addAttribute("cantidadPagos", pagos.size());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "reportes/ingresos";
    }

    @GetMapping("/reservas")
    public String reservas(
            @RequestParam(name = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        LocalDate inicio = desde != null ? desde
                : (hasta != null ? LocalDate.of(1900, 1, 1) : null);
        LocalDate fin = hasta != null ? hasta
                : (desde != null ? LocalDate.of(2100, 12, 31) : null);
        List<Reserva> reservas;

        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            model.addAttribute("error", "La fecha inicial no puede ser posterior a la fecha final.");
            reservas = List.of();
        } else if (inicio == null) {
            reservas = reservaRepository.findAllByOrderByFechaAscHoraInicioAsc();
        } else {
            reservas = reservaRepository.findByFechaBetweenOrderByFechaAscHoraInicioAsc(inicio, fin);
        }

        Map<Long, BigDecimal> pagosPorReserva = mapaPagosPorReserva();
        List<ReporteReservaFila> filas = new ArrayList<>();
        BigDecimal totalImporte = BigDecimal.ZERO;
        BigDecimal totalPagado = BigDecimal.ZERO;
        BigDecimal totalPendiente = BigDecimal.ZERO;

        for (Reserva reserva : reservas) {
            BigDecimal total = totalReserva(reserva);
            BigDecimal pagado = nz(pagosPorReserva.get(reserva.getId()));
            BigDecimal saldo = total.subtract(pagado).max(BigDecimal.ZERO);
            filas.add(new ReporteReservaFila(reserva, total, pagado, saldo,
                    estadoPago(total, pagado)));
            totalImporte = totalImporte.add(total);
            totalPagado = totalPagado.add(pagado);
            totalPendiente = totalPendiente.add(saldo);
        }

        model.addAttribute("filasReservas", filas);
        model.addAttribute("totalReservas", filas.size());
        model.addAttribute("totalImporteReservas", totalImporte);
        model.addAttribute("totalPagadoReservas", totalPagado);
        model.addAttribute("totalPendienteReservas", totalPendiente);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "reportes/reservas";
    }

    @GetMapping("/ocupacion")
    public String ocupacion(
            @RequestParam(name = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        LocalDate hoy = LocalDate.now();
        LocalDate inicio = desde != null ? desde
                : (hasta != null ? LocalDate.of(1900, 1, 1) : hoy);
        LocalDate fin = hasta != null ? hasta
                : (desde != null ? LocalDate.of(2100, 12, 31) : hoy);

        boolean rangoInvalido = inicio.isAfter(fin);
        if (rangoInvalido) {
            model.addAttribute("error", "La fecha inicial no puede ser posterior a la fecha final.");
        }

        List<Pista> pistas = pistaRepository.findAll(Sort.by("codigo"));
        List<Reserva> reservas = rangoInvalido ? List.of()
                : reservaRepository.findByFechaBetweenOrderByFechaAscHoraInicioAsc(inicio, fin);

        long disponibles = pistas.stream()
                .filter(pista -> pista.getEstado() == PistaEstado.DISPONIBLE)
                .count();
        long ocupadas = pistas.stream()
                .filter(pista -> pista.getEstado() == PistaEstado.OCUPADA
                        || pista.getEstado() == PistaEstado.RESERVADA)
                .count();
        long fueraServicio = pistas.stream()
                .filter(pista -> pista.getEstado() == PistaEstado.FUERA_DE_SERVICIO)
                .count();
        long mantenimiento = pistas.stream()
                .filter(pista -> pista.getEstado() == PistaEstado.MANTENIMIENTO)
                .count();

        List<OcupacionPistaFila> resumenPistas = new ArrayList<>();
        for (Pista pista : pistas) {
            List<Reserva> dePista = reservas.stream()
                    .filter(reserva -> reserva.getPista().getId().equals(pista.getId()))
                    .toList();
            resumenPistas.add(fila(pista.getCodigo(), pista.getEstado().getEtiqueta(),
                    null, dePista));
        }

        Map<String, List<Reserva>> agrupadas = new LinkedHashMap<>();
        for (Reserva reserva : reservas) {
            String clave = reserva.getPista().getCodigo() + "|" + reserva.getFecha();
            agrupadas.computeIfAbsent(clave, k -> new ArrayList<>()).add(reserva);
        }

        List<OcupacionPistaFila> filas = new ArrayList<>();
        for (Map.Entry<String, List<Reserva>> entrada : agrupadas.entrySet()) {
            Reserva primera = entrada.getValue().get(0);
            filas.add(fila(primera.getPista().getCodigo(),
                    primera.getPista().getEstado().getEtiqueta(),
                    primera.getFecha(), entrada.getValue()));
        }

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("totalPistas", pistas.size());
        model.addAttribute("pistasDisponiblesReporte", disponibles);
        model.addAttribute("pistasOcupadasReporte", ocupadas);
        model.addAttribute("pistasFueraServicioReporte", fueraServicio);
        model.addAttribute("pistasMantenimientoReporte", mantenimiento);
        model.addAttribute("resumenPistas", resumenPistas);
        model.addAttribute("filasOcupacion", filas);
        model.addAttribute("reservasPeriodo", reservas);
        model.addAttribute("totalReservasPeriodo", reservas.size());
        return "reportes/ocupacion";
    }

    private OcupacionPistaFila fila(String codigo, String estado, LocalDate fecha,
                                    List<Reserva> reservas) {
        long confirmadas = reservas.stream()
                .filter(reserva -> reserva.getEstado() == ReservaEstado.CONFIRMADA)
                .count();
        long enCurso = reservas.stream()
                .filter(reserva -> reserva.getEstado() == ReservaEstado.EN_CURSO)
                .count();
        long finalizadas = reservas.stream()
                .filter(reserva -> reserva.getEstado() == ReservaEstado.FINALIZADA)
                .count();
        long canceladas = reservas.stream()
                .filter(reserva -> reserva.getEstado() == ReservaEstado.CANCELADA)
                .count();
        return new OcupacionPistaFila(codigo, estado, fecha, reservas.size(),
                confirmadas, enCurso, finalizadas, canceladas);
    }

    private Map<Long, BigDecimal> mapaPagosPorReserva() {
        Map<Long, BigDecimal> mapa = new LinkedHashMap<>();
        for (Object[] fila : pagoRepository.totalPorReservaAgrupado(PagoEstado.PAGADO)) {
            Long reservaId = ((Number) fila[0]).longValue();
            mapa.put(reservaId, comoDecimal(fila[1]));
        }
        return mapa;
    }

    private BigDecimal totalReserva(Reserva reserva) {
        if (reserva == null || reserva.getTarifa() == null
                || reserva.getTarifa().getPrecio() == null) {
            return BigDecimal.ZERO;
        }
        // Q9: precio del bloque de la tarifa, sin multiplicar por jugadores.
        return reserva.getTarifa().getPrecio();
    }

    private String estadoPago(BigDecimal total, BigDecimal pagado) {
        if (pagado.compareTo(total) >= 0) {
            return "Pagada";
        }
        if (pagado.compareTo(BigDecimal.ZERO) > 0) {
            return "Abono parcial";
        }
        return "Pendiente";
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private BigDecimal comoDecimal(Object valor) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor instanceof BigDecimal decimal) {
            return decimal;
        }
        if (valor instanceof Number numero) {
            return new BigDecimal(numero.toString());
        }
        return new BigDecimal(valor.toString());
    }

    private Map<Long, String> fechasPago(List<Pago> pagos) {
        Map<Long, String> fechas = new LinkedHashMap<>();
        for (Pago pago : pagos) {
            if (pago.getFechaPago() != null) {
                fechas.put(pago.getId(), pago.getFechaPago().format(FORMATO_FECHA_PAGO));
            }
        }
        return fechas;
    }
}
