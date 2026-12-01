package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.PagoForm;
import com.example.boloadmin.domain.MedioPago;
import com.example.boloadmin.domain.Pago;
import com.example.boloadmin.domain.PagoEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.repository.PagoRepository;
import com.example.boloadmin.repository.ReservaRepository;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Registro y consulta de pagos (SDD-13, SDD-14 y SDD-24).
 *
 * No existe capa Service: el controlador usa directamente PagoRepository y
 * ReservaRepository. La fecha del pago se genera al confirmar el registro.
 */
@Controller
@RequestMapping("/pagos")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','CAJERO')")
public class PagoController {

    private static final DateTimeFormatter FORMATO_FECHA_PAGO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;

    public PagoController(PagoRepository pagoRepository,
                          ReservaRepository reservaRepository) {
        this.pagoRepository = pagoRepository;
        this.reservaRepository = reservaRepository;
    }

    @GetMapping
    public String listado(@RequestParam(name = "q", required = false) String q,
                          Model model) {
        String filtro = q == null ? "" : q.trim();
        List<Pago> pagos = filtro.isEmpty()
                ? pagoRepository.findAllByOrderByFechaPagoDesc()
                : pagoRepository.findByReservaCodigoContainingIgnoreCaseOrderByFechaPagoDesc(filtro);

        model.addAttribute("pagos", pagos);
        model.addAttribute("fechasPago", fechasPago(pagos));
        model.addAttribute("q", filtro);
        model.addAttribute("estadosPago", PagoEstado.values());
        model.addAttribute("totalPagosListado", pagos.size());
        model.addAttribute("totalRecaudadoListado", sumar(pagos));
        return "pagos/list";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(name = "reserva", required = false) Long reservaId,
                        Model model) {
        PagoForm form = new PagoForm();
        form.setReservaId(reservaId);
        form.setMedioPago(MedioPago.EFECTIVO);
        cargarVista(model, form);
        return "pagos/form";
    }

    @PostMapping
    @Transactional
    public String registrar(@Valid @ModelAttribute("pagoForm") PagoForm form,
                            BindingResult bindingResult,
                            Model model,
                            RedirectAttributes redirectAttributes) {

        Reserva reserva = form.getReservaId() == null
                ? null
                : reservaRepository.findById(form.getReservaId()).orElse(null);

        if (reserva == null) {
            bindingResult.rejectValue("reservaId", "reserva.inexistente",
                    "Selecciona una reserva registrada.");
        } else if (reserva.getEstado() == ReservaEstado.CANCELADA) {
            bindingResult.rejectValue("reservaId", "reserva.cancelada",
                    "No se pueden registrar pagos sobre una reserva cancelada.");
        } else if (reserva.getEstado() == ReservaEstado.FINALIZADA) {
            bindingResult.rejectValue("reservaId", "reserva.finalizada",
                    "No se pueden registrar pagos sobre una reserva finalizada.");
        }

        if (form.getValor() == null
                || form.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            bindingResult.rejectValue("valor", "valor.positivo",
                    "El valor del pago debe ser mayor que cero.");
        }

        if (reserva != null && form.getValor() != null
                && form.getValor().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal total = totalReserva(reserva);
            BigDecimal pagado = totalConfirmado(reserva.getId());
            BigDecimal pendiente = total.subtract(pagado).max(BigDecimal.ZERO);

            if (pendiente.compareTo(BigDecimal.ZERO) == 0) {
                bindingResult.rejectValue("valor", "reserva.pagada",
                        "La reserva ya está pagada en su totalidad.");
            } else if (form.getValor().compareTo(pendiente) > 0) {
                bindingResult.rejectValue("valor", "pago.excede",
                        "El valor no puede superar el saldo pendiente de "
                                + formatoMoneda(pendiente) + ".");
            }
        }

        if (bindingResult.hasErrors()) {
            cargarVista(model, form);
            return "pagos/form";
        }

        Pago pago = new Pago();
        pago.setReserva(reserva);
        pago.setValor(form.getValor());
        pago.setMedioPago(form.getMedioPago());
        pago.setEstado(PagoEstado.PAGADO);
        pago.setFechaPago(LocalDateTime.now());
        pagoRepository.saveAndFlush(pago);

        redirectAttributes.addFlashAttribute("success",
                "Pago de " + formatoMoneda(pago.getValor()) + " registrado para la reserva "
                        + reserva.getCodigo() + ".");
        return "redirect:/pagos/reserva/" + reserva.getId();
    }

    /**
     * Confirma o reversa un abono. Solo ADMIN_GENERAL y CAJERO pueden invocarlo
     * gracias a la regla de clase y a la defensa de URL en SecurityConfig.
     */
    @PostMapping("/{id}/estado")
    @Transactional
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam(name = "estado") String estadoParam,
                                RedirectAttributes redirectAttributes) {
        Pago pago = pagoRepository.findById(id).orElse(null);
        if (pago == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el pago solicitado.");
            return "redirect:/pagos";
        }

        Long reservaId = pago.getReserva().getId();
        PagoEstado nuevoEstado;
        try {
            nuevoEstado = PagoEstado.valueOf(estadoParam.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", "El estado enviado no es válido.");
            return "redirect:/pagos/reserva/" + reservaId;
        }

        if (nuevoEstado == PagoEstado.PAGADO) {
            Reserva reserva = pago.getReserva();
            BigDecimal total = totalReserva(reserva);
            BigDecimal confirmados = totalConfirmado(reservaId);
            if (pago.getEstado() == PagoEstado.PAGADO) {
                confirmados = confirmados.subtract(pago.getValor());
            }
            if (confirmados.add(pago.getValor()).compareTo(total) > 0) {
                redirectAttributes.addFlashAttribute("error",
                        "No se puede confirmar ese abono porque superaría el total de la reserva.");
                return "redirect:/pagos/reserva/" + reservaId;
            }
        }

        pago.setEstado(nuevoEstado);
        pagoRepository.saveAndFlush(pago);
        redirectAttributes.addFlashAttribute("success",
                "El abono fue marcado como " + nuevoEstado.getEtiqueta() + ".");
        return "redirect:/pagos/reserva/" + reservaId;
    }

    /** Consulta de caja: comprobante de un abono (responsabilidad del cajero). */
    @GetMapping("/{id}/comprobante")
    public String comprobante(@PathVariable Long id,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Pago pago = pagoRepository.findById(id).orElse(null);
        if (pago == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el comprobante solicitado.");
            return "redirect:/pagos";
        }
        model.addAttribute("pago", pago);
        model.addAttribute("fechaPago", pago.getFechaPago() == null
                ? "" : pago.getFechaPago().format(FORMATO_FECHA_PAGO));
        return "pagos/comprobante";
    }

    @GetMapping("/reserva/{id}")
    public String porReserva(@PathVariable Long id,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(id).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/pagos";
        }

        List<Pago> pagos = pagoRepository.findByReservaIdOrderByFechaPagoDesc(id);
        BigDecimal total = totalReserva(reserva);
        BigDecimal pagado = totalConfirmado(id);
        BigDecimal pendiente = total.subtract(pagado).max(BigDecimal.ZERO);

        model.addAttribute("reserva", reserva);
        model.addAttribute("pagos", pagos);
        model.addAttribute("fechasPago", fechasPago(pagos));
        model.addAttribute("estadosPago", PagoEstado.values());
        model.addAttribute("totalReserva", total);
        model.addAttribute("totalPagado", pagado);
        model.addAttribute("saldoPendiente", pendiente);
        model.addAttribute("estadoPago", estadoPago(total, pagado));
        return "pagos/reserva";
    }

    private void cargarVista(Model model, PagoForm form) {
        model.addAttribute("pagoForm", form);
        model.addAttribute("reservas",
                reservaRepository.findAllByOrderByFechaAscHoraInicioAsc());
        model.addAttribute("mediosPago", MedioPago.values());

        if (form.getReservaId() != null) {
            Reserva reserva = reservaRepository.findById(form.getReservaId()).orElse(null);
            if (reserva != null) {
                BigDecimal total = totalReserva(reserva);
                BigDecimal pagado = totalConfirmado(reserva.getId());
                model.addAttribute("reservaSeleccionada", reserva);
                model.addAttribute("totalReservaSeleccionada", total);
                model.addAttribute("pagadoReservaSeleccionada", pagado);
                model.addAttribute("saldoReservaSeleccionada",
                        total.subtract(pagado).max(BigDecimal.ZERO));
            }
        }
    }

    private BigDecimal totalReserva(Reserva reserva) {
        if (reserva == null || reserva.getTarifa() == null
                || reserva.getTarifa().getPrecio() == null) {
            return BigDecimal.ZERO;
        }
        // Q9: el precio de la tarifa corresponde al bloque reservado; no se
        // multiplica por jugadores porque la tarifa no está definida por persona.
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

    private Map<Long, String> fechasPago(List<Pago> pagos) {
        Map<Long, String> fechas = new LinkedHashMap<>();
        for (Pago pago : pagos) {
            if (pago.getFechaPago() != null) {
                fechas.put(pago.getId(), pago.getFechaPago().format(FORMATO_FECHA_PAGO));
            }
        }
        return fechas;
    }

    private BigDecimal totalConfirmado(Long reservaId) {
        return nz(pagoRepository.totalPorReserva(reservaId, PagoEstado.PAGADO));
    }

    private BigDecimal sumar(List<Pago> pagos) {
        return pagos.stream()
                .filter(pago -> pago.getEstado() == PagoEstado.PAGADO)
                .map(Pago::getValor)
                .filter(valor -> valor != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private String formatoMoneda(BigDecimal valor) {
        return "$" + nz(valor).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
