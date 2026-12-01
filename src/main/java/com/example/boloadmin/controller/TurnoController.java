package com.example.boloadmin.controller;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.TurnoEstado;
import com.example.boloadmin.domain.TurnoJuego;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TurnoJuegoRepository;
import java.time.LocalDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Operación de turnos de juego (SDD-11 y SDD-12). Un turno nace de una reserva
 * confirmada y, al finalizar, libera la pista y el bloque horario.
 */
@Controller
@RequestMapping("/turnos")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','COORDINADOR_PISTAS')")
public class TurnoController {

    private final TurnoJuegoRepository turnoJuegoRepository;
    private final ReservaRepository reservaRepository;
    private final PistaRepository pistaRepository;

    public TurnoController(TurnoJuegoRepository turnoJuegoRepository,
                           ReservaRepository reservaRepository,
                           PistaRepository pistaRepository) {
        this.turnoJuegoRepository = turnoJuegoRepository;
        this.reservaRepository = reservaRepository;
        this.pistaRepository = pistaRepository;
    }

    @GetMapping
    public String panel(Model model) {
        model.addAttribute("turnos", turnoJuegoRepository.findAllByOrderByHoraInicioRealDesc());
        model.addAttribute("reservasDisponibles",
                reservaRepository.findByEstadoOrderByFechaAscHoraInicioAsc(ReservaEstado.CONFIRMADA));
        model.addAttribute("enCurso", turnoJuegoRepository.countByEstado(TurnoEstado.EN_CURSO));
        model.addAttribute("finalizados", turnoJuegoRepository.countByEstado(TurnoEstado.FINALIZADO));
        model.addAttribute("pistasOcupadas",
                pistaRepository.findByEstadoOrderByCodigo(PistaEstado.OCUPADA));
        return "turnos/list";
    }

    @PostMapping("/iniciar/{reservaId}")
    @Transactional
    public String iniciar(@PathVariable Long reservaId,
                          RedirectAttributes redirectAttributes) {
        Reserva reserva = reservaRepository.findById(reservaId).orElse(null);
        if (reserva == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reserva solicitada.");
            return "redirect:/turnos";
        }
        if (!reserva.getEstado().esVigente()) {
            redirectAttributes.addFlashAttribute("error",
                    "Solo se puede iniciar un turno desde una reserva confirmada.");
            return "redirect:/turnos";
        }
        if (turnoJuegoRepository.findByReservaId(reservaId).isPresent()) {
            redirectAttributes.addFlashAttribute("error",
                    "Esa reserva ya tiene un turno registrado.");
            return "redirect:/turnos";
        }

        Pista pista = reserva.getPista();
        if (!pista.getEstado().esReservable()) {
            redirectAttributes.addFlashAttribute("error",
                    "La pista " + pista.getCodigo() + " no está disponible para iniciar el turno.");
            return "redirect:/turnos";
        }

        TurnoJuego turno = new TurnoJuego();
        turno.setReserva(reserva);
        turno.setHoraInicioReal(LocalDateTime.now());
        turno.setEstado(TurnoEstado.EN_CURSO);
        turnoJuegoRepository.saveAndFlush(turno);

        reserva.setEstado(ReservaEstado.EN_CURSO);
        reservaRepository.saveAndFlush(reserva);

        pista.setEstado(PistaEstado.OCUPADA);
        pistaRepository.saveAndFlush(pista);

        redirectAttributes.addFlashAttribute("success",
                "Turno iniciado en la pista " + pista.getCodigo() + " a las "
                        + turno.getHoraInicioReal().toLocalTime() + ".");
        return "redirect:/turnos";
    }

    @PostMapping("/{id}/finalizar")
    @Transactional
    public String finalizar(@PathVariable Long id,
                            RedirectAttributes redirectAttributes) {
        TurnoJuego turno = turnoJuegoRepository.findById(id).orElse(null);
        if (turno == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el turno solicitado.");
            return "redirect:/turnos";
        }
        if (turno.getEstado() != TurnoEstado.EN_CURSO) {
            redirectAttributes.addFlashAttribute("error", "Ese turno ya estaba finalizado.");
            return "redirect:/turnos";
        }

        turno.setHoraFinReal(LocalDateTime.now());
        turno.setEstado(TurnoEstado.FINALIZADO);
        turnoJuegoRepository.saveAndFlush(turno);

        Reserva reserva = turno.getReserva();
        reserva.setEstado(ReservaEstado.FINALIZADA);
        reserva.setSlotKey(null);
        reservaRepository.saveAndFlush(reserva);

        Pista pista = reserva.getPista();
        pista.setEstado(PistaEstado.DISPONIBLE);
        pistaRepository.saveAndFlush(pista);

        redirectAttributes.addFlashAttribute("success",
                "Turno finalizado a las " + turno.getHoraFinReal().toLocalTime()
                        + ". La pista " + pista.getCodigo() + " está disponible nuevamente.");
        return "redirect:/turnos";
    }
}
