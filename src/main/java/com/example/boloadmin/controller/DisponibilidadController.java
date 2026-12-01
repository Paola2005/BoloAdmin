package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.DisponibilidadFila;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Consulta real de disponibilidad (SDD-08). Una pista solo aparece libre si
 * está operativamente disponible y no tiene reservas activas que se solapen.
 */
@Controller
@RequestMapping("/disponibilidad")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','RECEPCIONISTA','COORDINADOR_PISTAS','CLIENTE')")
public class DisponibilidadController {

    private final PistaRepository pistaRepository;
    private final ReservaRepository reservaRepository;
    private final List<LocalTime> horarios;

    public DisponibilidadController(
            PistaRepository pistaRepository,
            ReservaRepository reservaRepository,
            @Value("${boloadmin.reservas.horarios:10:00,12:00,14:00,16:00,18:00,20:00,22:00}")
            String horariosConfig) {
        this.pistaRepository = pistaRepository;
        this.reservaRepository = reservaRepository;
        this.horarios = Arrays.stream(horariosConfig.split(","))
                .map(String::trim)
                .filter(valor -> !valor.isEmpty())
                .map(LocalTime::parse)
                .distinct()
                .sorted()
                .toList();
    }

    @GetMapping
    public String consultar(
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(name = "inicio", required = false) String inicioParam,
            @RequestParam(name = "fin", required = false) String finParam,
            Model model) {

        LocalDate fechaConsulta = fecha == null ? LocalDate.now() : fecha;
        LocalTime primerHorario = horarios.isEmpty() ? LocalTime.of(10, 0) : horarios.get(0);
        LocalTime inicio = parsearHora(inicioParam, primerHorario);
        LocalTime fin = parsearHora(finParam, inicio.plusMinutes(60));

        String aviso = null;
        if (inicio == null) {
            aviso = "Indica una hora de inicio válida con formato HH:MM.";
            inicio = primerHorario;
        }
        if (fin == null || !fin.isAfter(inicio)) {
            aviso = "La hora de fin debe ser posterior a la de inicio y dentro del mismo día.";
            fin = inicio.plusMinutes(60);
        }

        List<DisponibilidadFila> filas = new ArrayList<>();
        for (Pista pista : pistaRepository.findAll(Sort.by("codigo"))) {
            if (!pista.getEstado().esReservable()) {
                filas.add(new DisponibilidadFila(
                        pista, false, pista.getEstado().getEtiqueta(),
                        "Estado operativo: " + pista.getEstado().getEtiqueta()
                                + ". No se pueden crear reservas.", null));
                continue;
            }

            List<Reserva> solapes = reservaRepository.findSolapes(
                    pista.getId(), fechaConsulta, ReservaEstado.activas(), inicio, fin);
            if (solapes.isEmpty()) {
                filas.add(new DisponibilidadFila(
                        pista, true, "Libre",
                        "Sin reservas activas en el intervalo consultado.", null));
            } else {
                Reserva reserva = solapes.get(0);
                filas.add(new DisponibilidadFila(
                        pista, false, "Ocupada",
                        "Reserva activa en este intervalo. Franja no disponible.",
                        reserva));
            }
        }

        model.addAttribute("fecha", fechaConsulta);
        model.addAttribute("inicio", inicio);
        model.addAttribute("fin", fin);
        model.addAttribute("horarios", horarios);
        model.addAttribute("filas", filas);
        model.addAttribute("aviso", aviso);
        return "reservas/disponibilidad";
    }

    private LocalTime parsearHora(String valor, LocalTime porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return LocalTime.parse(valor.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
