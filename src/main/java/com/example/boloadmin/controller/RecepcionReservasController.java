package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.ReservaAdminForm;
import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.PagoEstado;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.domain.TurnoJuego;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.PagoRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.TurnoJuegoRepository;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Panel de recepción de reservas: listado, alta, detalle, modificación y
 * cancelación. Los controladores invocan directamente los repositorios JPA.
 */
@Controller
@RequestMapping("/recepcion/reservas")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','RECEPCIONISTA')")
public class RecepcionReservasController {

    private final ReservaRepository reservaRepository;
    private final ClienteRepository clienteRepository;
    private final PistaRepository pistaRepository;
    private final TarifaRepository tarifaRepository;
    private final TurnoJuegoRepository turnoJuegoRepository;
    private final PagoRepository pagoRepository;

    public RecepcionReservasController(ReservaRepository reservaRepository,
                                       ClienteRepository clienteRepository,
                                       PistaRepository pistaRepository,
                                       TarifaRepository tarifaRepository,
                                       TurnoJuegoRepository turnoJuegoRepository,
                                       PagoRepository pagoRepository) {
        this.reservaRepository = reservaRepository;
        this.clienteRepository = clienteRepository;
        this.pistaRepository = pistaRepository;
        this.tarifaRepository = tarifaRepository;
        this.turnoJuegoRepository = turnoJuegoRepository;
        this.pagoRepository = pagoRepository;
    }

    @GetMapping
    public String listado(
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model model) {

        List<Reserva> reservas = fecha == null
                ? reservaRepository.findAllByOrderByFechaAscHoraInicioAsc()
                : reservaRepository.findByFechaOrderByHoraInicioAsc(fecha);

        model.addAttribute("reservas", reservas);
        model.addAttribute("fechaFiltro", fecha);
        return "reservas/recepcion";
    }

    @GetMapping("/nueva")
    public String nueva(
            @RequestParam(name = "cliente", required = false) Long cliente,
            @RequestParam(name = "pista", required = false) Long pista,
            @RequestParam(name = "tarifa", required = false) Long tarifa,
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(name = "inicio", required = false) String inicio,
            @RequestParam(name = "fin", required = false) String fin,
            Model model) {

        ReservaAdminForm form = new ReservaAdminForm();
        form.setClienteId(cliente);
        form.setPistaId(pista);
        form.setTarifaId(tarifa);
        form.setFecha(fecha == null ? LocalDate.now() : fecha);
        form.setHoraInicio(inicio);
        form.setHoraFin(fin);
        form.setJugadores(1);

        model.addAttribute("reservaAdminForm", form);
        model.addAttribute("esEdicion", false);
        model.addAttribute("actionUrl", "/recepcion/reservas");
        cargarCatalogos(model);
        return "reservas/admin-form";
    }

    @PostMapping
    @Transactional
    public String crear(@Valid @ModelAttribute("reservaAdminForm") ReservaAdminForm form,
                        BindingResult bindingResult,
                        Model model,
                        RedirectAttributes redirectAttributes) {

        if (!validar(form, null, bindingResult)) {
            model.addAttribute("reservaAdminForm", form);
            model.addAttribute("esEdicion", false);
            cargarCatalogos(model);
            return "reservas/admin-form";
        }

        Cliente cliente = clienteRepository.findById(form.getClienteId()).orElseThrow();
        Pista pista = pistaRepository.findById(form.getPistaId()).orElseThrow();
        Tarifa tarifa = tarifaRepository.findById(form.getTarifaId()).orElseThrow();

        Reserva reserva = new Reserva();
        reserva.setCodigo(reservaRepository.generarCodigoUnico());
        reserva.setCliente(cliente);
        reserva.setUsuario(cliente.getUsuario());
        reserva.setPista(pista);
        reserva.setTarifa(tarifa);
        reserva.setFecha(form.getFecha());
        reserva.setHoraInicio(LocalTime.parse(form.getHoraInicio()));
        reserva.setHoraFin(LocalTime.parse(form.getHoraFin()));
        reserva.setJugadores(form.getJugadores());
        reserva.setCreadaEn(LocalDateTime.now());
        reserva.setEstado(ReservaEstado.CONFIRMADA);
        reserva.setSlotKey(claveSlot(pista.getId(), form.getFecha(), reserva.getHoraInicio()));
        reservaRepository.saveAndFlush(reserva);

        redirectAttributes.addFlashAttribute("success",
                "Reserva " + reserva.getCodigo() + " confirmada para " + cliente.getNombre() + ".");
        return "redirect:/recepcion/reservas/" + reserva.getId();
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(id).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/recepcion/reservas";
        }

        BigDecimal totalReserva = reserva.getTarifa() == null
                || reserva.getTarifa().getPrecio() == null
                ? BigDecimal.ZERO : reserva.getTarifa().getPrecio();
        BigDecimal confirmado = pagoRepository.totalPorReserva(id, PagoEstado.PAGADO);
        BigDecimal totalPagado = confirmado == null ? BigDecimal.ZERO : confirmado;
        BigDecimal saldoPendiente = totalReserva.subtract(totalPagado).max(BigDecimal.ZERO);
        String estadoPago = totalPagado.compareTo(totalReserva) >= 0
                ? "Pagada" : (totalPagado.compareTo(BigDecimal.ZERO) > 0
                ? "Abono parcial" : "Pendiente");

        model.addAttribute("reserva", reserva);
        model.addAttribute("turno", turnoJuegoRepository.findByReservaId(id).orElse(null));
        model.addAttribute("totalReserva", totalReserva);
        model.addAttribute("totalPagado", totalPagado);
        model.addAttribute("saldoPendiente", saldoPendiente);
        model.addAttribute("estadoPago", estadoPago);
        return "reservas/detalle";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(id).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/recepcion/reservas";
        }
        if (!reserva.getEstado().esVigente()) {
            redirectAttributes.addFlashAttribute("error",
                    "Solo se pueden modificar reservas confirmadas que aún no hayan iniciado turno.");
            return "redirect:/recepcion/reservas/" + id;
        }

        ReservaAdminForm form = new ReservaAdminForm();
        form.setClienteId(reserva.getCliente() == null ? null : reserva.getCliente().getId());
        form.setPistaId(reserva.getPista().getId());
        form.setTarifaId(reserva.getTarifa().getId());
        form.setFecha(reserva.getFecha());
        form.setHoraInicio(reserva.getHoraInicio().toString());
        form.setHoraFin(reserva.getHoraFin().toString());
        form.setJugadores(reserva.getJugadores());

        model.addAttribute("reservaAdminForm", form);
        model.addAttribute("esEdicion", true);
        model.addAttribute("reservaId", id);
        model.addAttribute("actionUrl", "/recepcion/reservas/" + id);
        cargarCatalogos(model);
        return "reservas/admin-form";
    }

    @PostMapping("/{id}")
    @Transactional
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("reservaAdminForm") ReservaAdminForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(id).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/recepcion/reservas";
        }
        if (!reserva.getEstado().esVigente()) {
            redirectAttributes.addFlashAttribute("error",
                    "Solo se pueden modificar reservas confirmadas que aún no hayan iniciado turno.");
            return "redirect:/recepcion/reservas/" + id;
        }

        if (!validar(form, id, bindingResult)) {
            model.addAttribute("reservaAdminForm", form);
            model.addAttribute("esEdicion", true);
            model.addAttribute("reservaId", id);
            model.addAttribute("actionUrl", "/recepcion/reservas/" + id);
            cargarCatalogos(model);
            return "reservas/admin-form";
        }

        Cliente cliente = clienteRepository.findById(form.getClienteId()).orElseThrow();
        Pista pista = pistaRepository.findById(form.getPistaId()).orElseThrow();
        Tarifa tarifa = tarifaRepository.findById(form.getTarifaId()).orElseThrow();

        reserva.setCliente(cliente);
        reserva.setUsuario(cliente.getUsuario());
        reserva.setPista(pista);
        reserva.setTarifa(tarifa);
        reserva.setFecha(form.getFecha());
        reserva.setHoraInicio(LocalTime.parse(form.getHoraInicio()));
        reserva.setHoraFin(LocalTime.parse(form.getHoraFin()));
        reserva.setJugadores(form.getJugadores());
        reserva.setSlotKey(claveSlot(pista.getId(), form.getFecha(), reserva.getHoraInicio()));
        reservaRepository.saveAndFlush(reserva);

        redirectAttributes.addFlashAttribute("success",
                "La reserva " + reserva.getCodigo() + " fue modificada.");
        return "redirect:/recepcion/reservas/" + id;
    }

    @PostMapping("/{id}/cancelar")
    @Transactional
    public String cancelar(@PathVariable Long id,
                           RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(id).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/recepcion/reservas";
        }
        if (!reserva.getEstado().esVigente()) {
            redirectAttributes.addFlashAttribute("error",
                    "Solo se pueden cancelar reservas confirmadas que aún no hayan iniciado turno.");
            return "redirect:/recepcion/reservas/" + id;
        }

        reserva.setEstado(ReservaEstado.CANCELADA);
        reserva.setSlotKey(null);
        reservaRepository.saveAndFlush(reserva);

        redirectAttributes.addFlashAttribute("success",
                "La reserva " + reserva.getCodigo() + " fue cancelada y la franja quedó libre.");
        return "redirect:/recepcion/reservas/" + id;
    }

    private boolean validar(ReservaAdminForm form, Long idExcluido, BindingResult bindingResult) {
        Cliente cliente = form.getClienteId() == null
                ? null : clienteRepository.findById(form.getClienteId()).orElse(null);
        if (cliente == null) {
            bindingResult.rejectValue("clienteId", "cliente.inexistente",
                    "Selecciona un cliente registrado.");
        }

        Pista pista = form.getPistaId() == null
                ? null : pistaRepository.findById(form.getPistaId()).orElse(null);
        if (pista == null) {
            bindingResult.rejectValue("pistaId", "pista.inexistente",
                    "Selecciona una pista registrada.");
        } else if (!pista.getEstado().esReservable()) {
            bindingResult.rejectValue("pistaId", "pista.noDisponible",
                    "La pista está " + pista.getEstado().getEtiqueta().toLowerCase()
                            + ": no se pueden crear reservas sobre ella.");
        }

        Tarifa tarifa = form.getTarifaId() == null
                ? null : tarifaRepository.findById(form.getTarifaId()).orElse(null);
        if (tarifa == null) {
            bindingResult.rejectValue("tarifaId", "tarifa.inexistente",
                    "Selecciona una tarifa registrada.");
        } else if (!tarifa.isActiva()) {
            bindingResult.rejectValue("tarifaId", "tarifa.noActiva",
                    "La tarifa seleccionada no está activa.");
        }

        if (form.getFecha() == null) {
            bindingResult.rejectValue("fecha", "fecha.obligatoria", "Selecciona una fecha.");
        } else if (form.getFecha().isBefore(LocalDate.now())) {
            bindingResult.rejectValue("fecha", "fecha.pasada",
                    "No se puede reservar en una fecha pasada.");
        }

        LocalTime inicio = null;
        LocalTime fin = null;
        try {
            if (form.getHoraInicio() != null) {
                inicio = LocalTime.parse(form.getHoraInicio());
            }
            if (form.getHoraFin() != null) {
                fin = LocalTime.parse(form.getHoraFin());
            }
        } catch (DateTimeParseException ex) {
            bindingResult.rejectValue("horaInicio", "hora.formato",
                    "Usa horarios válidos con formato HH:MM.");
        }

        if (inicio != null && fin != null && !fin.isAfter(inicio)) {
            bindingResult.rejectValue("horaFin", "hora.finInvalida",
                    "La hora de finalización debe ser posterior a la de inicio.");
        }

        if (pista != null && form.getJugadores() != null && pista.getCapacidad() != null
                && form.getJugadores() > pista.getCapacidad()) {
            bindingResult.rejectValue("jugadores", "jugadores.capacidad",
                    "La pista solo admite " + pista.getCapacidad() + " jugadores.");
        }

        if (pista != null && form.getFecha() != null && inicio != null && fin != null
                && fin.isAfter(inicio)) {
            List<Reserva> solapes = new ArrayList<>(reservaRepository.findSolapes(
                    pista.getId(), form.getFecha(), ReservaEstado.activas(), inicio, fin));
            solapes.removeIf(reserva -> idExcluido != null && reserva.getId().equals(idExcluido));
            if (!solapes.isEmpty()) {
                Reserva ocupante = solapes.get(0);
                bindingResult.rejectValue("horaInicio", "hora.ocupada",
                        "La pista no está disponible: reserva " + ocupante.getCodigo()
                                + " de " + ocupante.getHoraInicio() + " a " + ocupante.getHoraFin()
                                + ".");
            }
        }

        return !bindingResult.hasErrors();
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("clientes", clienteRepository.findAll(Sort.by("nombre")));
        model.addAttribute("pistas", pistaRepository.findAll(Sort.by("codigo")));
        model.addAttribute("tarifas", tarifaRepository.findAll(Sort.by("nombre")));
    }

    private String claveSlot(Long pistaId, LocalDate fecha, LocalTime inicio) {
        return pistaId + "|" + fecha + "|" + inicio;
    }
}
