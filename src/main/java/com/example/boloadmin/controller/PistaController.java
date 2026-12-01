package com.example.boloadmin.controller;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.security.RolHelper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pistas")
public class PistaController {

    private final PistaRepository pistaRepository;

    public PistaController(PistaRepository pistaRepository) {
        this.pistaRepository = pistaRepository;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public String listado(@RequestParam(name = "q", required = false) String q,
                          Authentication authentication,
                          Model model) {
        String filtro = q == null ? "" : q.trim();
        String filtroLower = filtro.toLowerCase(Locale.ROOT);

        // El cliente solo ve pistas disponibles y una vista read-only específica.
        if (RolHelper.tieneRol(authentication, Rol.CLIENTE)) {
            List<Pista> disponibles = pistaRepository.findByEstadoOrderByCodigo(PistaEstado.DISPONIBLE)
                    .stream()
                    .filter(pista -> filtroLower.isEmpty()
                            || pista.getCodigo().toLowerCase(Locale.ROOT).contains(filtroLower))
                    .toList();
            model.addAttribute("pistas", disponibles);
            model.addAttribute("q", filtro);
            return "pistas/disponibilidad";
        }

        List<Pista> pistas;
        if (filtro.isEmpty()) {
            pistas = pistaRepository.findAll(Sort.by("codigo"));
        } else {
            pistas = pistaRepository
                    .findByCodigoContainingIgnoreCaseOrDescripcionContainingIgnoreCase(filtro, filtro);
        }

        model.addAttribute("pistas", pistas);
        model.addAttribute("q", filtro);
        cargarEstados(model);
        return "pistas/list";
    }

    @GetMapping("/nueva")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String nueva(Model model) {
        model.addAttribute("pista", new Pista());
        cargarEstados(model);
        return "pistas/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String crear(@Valid @ModelAttribute Pista pista,
                        BindingResult bindingResult,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        normalizar(pista);

        if (bindingResult.hasErrors() || codigoDuplicado(pista)) {
            if (codigoDuplicado(pista) && !bindingResult.hasFieldErrors("codigo")) {
                bindingResult.rejectValue("codigo", "codigo.duplicado", "Ya existe una pista con ese código");
            }
            model.addAttribute("pista", pista);
            cargarEstados(model);
            return "pistas/form";
        }

        pista.setId(null);
        pistaRepository.save(pista);
        redirectAttributes.addFlashAttribute("success", "La pista " + pista.getCodigo() + " fue creada.");
        return "redirect:/pistas";
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Pista> pista = pistaRepository.findById(id);
        if (pista.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la pista solicitada.");
            return "redirect:/pistas";
        }

        model.addAttribute("pista", pista.get());
        cargarEstados(model);
        return "pistas/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute Pista pista,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (!pistaRepository.existsById(id)) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la pista solicitada.");
            return "redirect:/pistas";
        }

        normalizar(pista);
        pista.setId(id);

        if (bindingResult.hasErrors() || codigoDuplicado(pista)) {
            if (codigoDuplicado(pista) && !bindingResult.hasFieldErrors("codigo")) {
                bindingResult.rejectValue("codigo", "codigo.duplicado", "Ya existe una pista con ese código");
            }
            model.addAttribute("pista", pista);
            cargarEstados(model);
            return "pistas/form";
        }

        pistaRepository.save(pista);
        redirectAttributes.addFlashAttribute("success", "La pista " + pista.getCodigo() + " fue actualizada.");
        return "redirect:/pistas";
    }

    @PostMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN_GENERAL','TECNICO_MANTENIMIENTO')")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam("estado") PistaEstado estado,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        // El técnico solo puede marcar mantenimiento. Volver a DISPONIBLE
        // requiere autorización administrativa: no existe flujo de aprobación en este sprint.
        if (RolHelper.tieneRol(authentication, Rol.TECNICO_MANTENIMIENTO)
                && estado != PistaEstado.MANTENIMIENTO) {
            throw new AccessDeniedException(
                    "El técnico solo puede actualizar el estado a MANTENIMIENTO.");
        }

        Optional<Pista> existente = pistaRepository.findById(id);
        if (existente.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la pista solicitada.");
            return "redirect:/pistas";
        }

        Pista pista = existente.get();
        pista.setEstado(estado);
        pistaRepository.save(pista);
        redirectAttributes.addFlashAttribute("success",
                "Estado de la pista " + pista.getCodigo() + " actualizado a " + estado.getEtiqueta() + ".");
        return "redirect:/pistas";
    }

    private void normalizar(Pista pista) {
        if (pista.getCodigo() != null) {
            pista.setCodigo(pista.getCodigo().trim().toUpperCase());
        }
        if (pista.getDescripcion() != null) {
            pista.setDescripcion(pista.getDescripcion().trim());
        }
    }

    private boolean codigoDuplicado(Pista pista) {
        if (pista.getCodigo() == null || pista.getCodigo().isBlank()) {
            return false;
        }
        return pista.getId() == null
                ? pistaRepository.existsByCodigo(pista.getCodigo())
                : pistaRepository.findByCodigo(pista.getCodigo())
                        .map(otra -> !otra.getId().equals(pista.getId()))
                        .orElse(false);
    }

    private void cargarEstados(Model model) {
        model.addAttribute("estados", PistaEstado.values());
    }
}
