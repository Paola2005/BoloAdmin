package com.example.boloadmin.controller;

import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Página pública del establecimiento.
 *
 * La Landing no depende del panel administrativo: consulta directamente los
 * repositorios JPA para mostrar solo pistas disponibles y tarifas activas.
 * La información de contacto se deja configurable y nunca se inventa.
 */
@Controller
public class HomeController {

    private final PistaRepository pistaRepository;
    private final TarifaRepository tarifaRepository;

    @Value("${boloadmin.contacto.telefono:}")
    private String telefono;

    @Value("${boloadmin.contacto.correo:}")
    private String correo;

    @Value("${boloadmin.contacto.direccion:}")
    private String direccion;

    @Value("${boloadmin.contacto.horario:}")
    private String horario;

    @Value("${boloadmin.contacto.facebook:}")
    private String facebook;

    @Value("${boloadmin.contacto.instagram:}")
    private String instagram;

    @Value("${boloadmin.contacto.whatsapp:}")
    private String whatsapp;

    public HomeController(PistaRepository pistaRepository, TarifaRepository tarifaRepository) {
        this.pistaRepository = pistaRepository;
        this.tarifaRepository = tarifaRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("pistas",
                pistaRepository.findByEstadoOrderByCodigo(PistaEstado.DISPONIBLE));
        model.addAttribute("tarifas",
                tarifaRepository.findByActivaTrueOrderByNombreAsc());
        model.addAttribute("contacto", Map.of(
                "telefono", texto(telefono),
                "correo", texto(correo),
                "direccion", texto(direccion),
                "horario", texto(horario),
                "facebook", texto(facebook),
                "instagram", texto(instagram),
                "whatsapp", texto(whatsapp)
        ));
        return "landing/index";
    }

    @GetMapping("/privacidad")
    public String privacidad() {
        return "informacion/privacidad";
    }

    @GetMapping("/terminos")
    public String terminos() {
        return "informacion/terminos";
    }

    private String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
