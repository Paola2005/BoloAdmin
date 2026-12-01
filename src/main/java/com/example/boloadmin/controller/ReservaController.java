package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.ReservaForm;
import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
 * Módulo real de reservas del cliente.
 *
 * No hay capa Service: el controlador coordina los repositorios JPA. La
 * disponibilidad se calcula contra la tabla reservas, no con datos simulados.
 */
@Controller
@RequestMapping("/reservas")
@PreAuthorize("hasRole('CLIENTE')")
public class ReservaController {

    private final ReservaRepository reservaRepository;
    private final PistaRepository pistaRepository;
    private final TarifaRepository tarifaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final List<LocalTime> horarios;

    public ReservaController(ReservaRepository reservaRepository,
                             PistaRepository pistaRepository,
                             TarifaRepository tarifaRepository,
                             UsuarioRepository usuarioRepository,
                             ClienteRepository clienteRepository,
                             @Value("${boloadmin.reservas.horarios:10:00,12:00,14:00,16:00,18:00,20:00,22:00}")
                             String horariosConfig) {
        this.reservaRepository = reservaRepository;
        this.pistaRepository = pistaRepository;
        this.tarifaRepository = tarifaRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.horarios = Arrays.stream(horariosConfig.split(","))
                .map(String::trim)
                .filter(valor -> !valor.isEmpty())
                .map(LocalTime::parse)
                .distinct()
                .sorted()
                .toList();
    }

    @GetMapping
    public String formulario(@RequestParam(name = "pista", required = false) Long pista,
                             @RequestParam(name = "tarifa", required = false) Long tarifa,
                             Authentication authentication,
                             Model model) {
        Usuario usuario = usuarioActual(authentication);
        ReservaForm form = new ReservaForm();
        form.setPistaId(pista);
        form.setTarifaId(tarifa);
        form.setFecha(LocalDate.now());
        cargarVista(model, form, usuario);
        return "reservas/form";
    }

    @PostMapping
    @Transactional
    public String crear(@Valid @ModelAttribute("reservaForm") ReservaForm form,
                        BindingResult bindingResult,
                        Authentication authentication,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioActual(authentication);

        if (bindingResult.hasErrors()) {
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        Pista pista = pistaRepository.findById(form.getPistaId()).orElse(null);
        if (pista == null) {
            bindingResult.rejectValue("pistaId", "pista.inexistente", "La pista seleccionada no existe.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }
        if (pista.getEstado() != PistaEstado.DISPONIBLE) {
            bindingResult.rejectValue("pistaId", "pista.noDisponible",
                    "Esa pista no está disponible en este momento.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        Tarifa tarifa = tarifaRepository.findById(form.getTarifaId()).orElse(null);
        if (tarifa == null || !tarifa.isActiva()) {
            bindingResult.rejectValue("tarifaId", "tarifa.noActiva",
                    "La tarifa seleccionada no está activa.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        LocalDate fecha = form.getFecha();
        if (fecha.isBefore(LocalDate.now())) {
            bindingResult.rejectValue("fecha", "fecha.pasada", "No se puede reservar en una fecha pasada.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        LocalTime inicio;
        try {
            inicio = LocalTime.parse(form.getHoraInicio());
        } catch (DateTimeParseException ex) {
            bindingResult.rejectValue("horaInicio", "hora.formato", "Selecciona un horario válido.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        if (!horarios.contains(inicio)) {
            bindingResult.rejectValue("horaInicio", "hora.noPermitida",
                    "Ese horario no está dentro de los bloques disponibles.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        LocalTime fin = inicio.plusMinutes(tarifa.getDuracionMinutos());
        if (!fin.isAfter(inicio)) {
            bindingResult.rejectValue("tarifaId", "tarifa.duracion",
                    "La duración de esa tarifa supera el horario disponible.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        boolean ocupado = !reservaRepository.findSolapes(
                pista.getId(), fecha, ReservaEstado.activas(), inicio, fin).isEmpty();

        if (ocupado) {
            bindingResult.rejectValue("horaInicio", "hora.ocupada",
                    "Ese bloque ya está reservado para esta pista. Elige otro horario.");
            cargarVista(model, form, usuario);
            return "reservas/form";
        }

        Reserva reserva = new Reserva();
        reserva.setCodigo(reservaRepository.generarCodigoUnico());
        reserva.setUsuario(usuario);
        reserva.setCliente(clienteTitular(usuario));
        reserva.setPista(pista);
        reserva.setTarifa(tarifa);
        reserva.setFecha(fecha);
        reserva.setHoraInicio(inicio);
        reserva.setHoraFin(fin);
        reserva.setJugadores(1);
        reserva.setSlotKey(claveSlot(pista.getId(), fecha, inicio));
        reserva.setCreadaEn(LocalDateTime.now());
        reserva.setEstado(ReservaEstado.CONFIRMADA);
        reservaRepository.saveAndFlush(reserva);

        redirectAttributes.addFlashAttribute("success",
                "Reserva confirmada: " + pista.getCodigo() + " · " + fecha + " · " + inicio
                        + " a " + fin + ".");
        return "redirect:/reservas";
    }

    @PostMapping("/{id}/cancelar")
    @Transactional
    public String cancelar(@PathVariable Long id,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioActual(authentication);
        Reserva reserva = reservaRepository.findByIdAndUsuarioId(id, usuario.getId()).orElse(null);

        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró esa reserva.");
            return "redirect:/reservas";
        }
        if (!reserva.getEstado().esVigente()) {
            redirectAttributes.addFlashAttribute("error",
                    "Solo se pueden cancelar reservas confirmadas que aún no hayan iniciado turno.");
            return "redirect:/reservas";
        }

        reserva.setEstado(ReservaEstado.CANCELADA);
        reserva.setSlotKey(null);
        reservaRepository.saveAndFlush(reserva);

        redirectAttributes.addFlashAttribute("success", "La reserva fue cancelada y el bloque quedó libre.");
        return "redirect:/reservas";
    }

    private Usuario usuarioActual(Authentication authentication) {
        return usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("No se encontró el usuario autenticado."));
    }

    /**
     * Toda reserva del portal tiene un Cliente titular. Si el usuario semilla
     * no lo tenía, se crea una sola vez a partir de sus propios datos.
     */
    private Cliente clienteTitular(Usuario usuario) {
        Cliente cliente = clienteRepository.findByUsuarioId(usuario.getId())
                .orElseGet(() -> clienteRepository.findByCorreoIgnoreCase(usuario.getCorreo())
                        .orElse(null));
        if (cliente != null) {
            return cliente;
        }
        cliente = new Cliente();
        cliente.setNombre(usuario.getNombre());
        cliente.setCorreo(usuario.getCorreo());
        cliente.setUsuario(usuario);
        return clienteRepository.saveAndFlush(cliente);
    }

    private void cargarVista(Model model, ReservaForm form, Usuario usuario) {
        if (!model.containsAttribute("reservaForm")) {
            model.addAttribute("reservaForm", form);
        }
        model.addAttribute("pistas",
                pistaRepository.findByEstadoOrderByCodigo(PistaEstado.DISPONIBLE));
        model.addAttribute("tarifas",
                tarifaRepository.findByActivaTrueOrderByNombreAsc());
        model.addAttribute("horarios", horarios);
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("misReservas",
                reservaRepository.findByUsuarioIdOrderByFechaDescHoraInicioDesc(usuario.getId()));
    }

    private String claveSlot(Long pistaId, LocalDate fecha, LocalTime inicio) {
        return pistaId + "|" + fecha + "|" + inicio;
    }
}
