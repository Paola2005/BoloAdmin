package com.example.boloadmin.controller;

import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.security.RolHelper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/tarifas")
public class TarifaController {

    private final TarifaRepository tarifaRepository;

    public TarifaController(TarifaRepository tarifaRepository) {
        this.tarifaRepository = tarifaRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_GENERAL','RECEPCIONISTA','CAJERO','CLIENTE')")
    public String listado(@RequestParam(name = "q", required = false) String q,
                          Authentication authentication,
                          Model model) {
        String filtro = q == null ? "" : q.trim();
        String filtroLower = filtro.toLowerCase(Locale.ROOT);
        boolean administrador = RolHelper.esAdministrador(authentication);
        boolean cliente = RolHelper.tieneRol(authentication, Rol.CLIENTE);

        List<Tarifa> tarifas;
        if (administrador) {
            tarifas = filtro.isEmpty()
                    ? tarifaRepository.findAll(Sort.by("nombre"))
                    : tarifaRepository.findByNombreContainingIgnoreCase(filtro);
        } else {
            // Recepcionista, cajero y cliente solo consultan tarifas activas.
            tarifas = tarifaRepository.findByActivaTrueOrderByNombreAsc()
                    .stream()
                    .filter(tarifa -> filtroLower.isEmpty()
                            || tarifa.getNombre().toLowerCase(Locale.ROOT).contains(filtroLower))
                    .toList();
        }

        model.addAttribute("tarifas", tarifas);
        model.addAttribute("q", filtro);
        return cliente ? "tarifas/disponibles" : "tarifas/list";
    }

    @GetMapping("/nueva")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String nueva(Model model) {
        model.addAttribute("tarifa", new Tarifa());
        return "tarifas/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String crear(@Valid @ModelAttribute Tarifa tarifa,
                        BindingResult bindingResult,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        normalizar(tarifa);
        if (bindingResult.hasErrors()) {
            model.addAttribute("tarifa", tarifa);
            return "tarifas/form";
        }

        tarifa.setId(null);
        tarifaRepository.save(tarifa);
        redirectAttributes.addFlashAttribute("success", "La tarifa " + tarifa.getNombre() + " fue creada.");
        return "redirect:/tarifas";
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Tarifa> tarifa = tarifaRepository.findById(id);
        if (tarifa.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la tarifa solicitada.");
            return "redirect:/tarifas";
        }

        model.addAttribute("tarifa", tarifa.get());
        return "tarifas/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_GENERAL')")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute Tarifa tarifa,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (!tarifaRepository.existsById(id)) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la tarifa solicitada.");
            return "redirect:/tarifas";
        }

        normalizar(tarifa);
        tarifa.setId(id);

        if (bindingResult.hasErrors()) {
            model.addAttribute("tarifa", tarifa);
            return "tarifas/form";
        }

        tarifaRepository.save(tarifa);
        redirectAttributes.addFlashAttribute("success", "La tarifa " + tarifa.getNombre() + " fue actualizada.");
        return "redirect:/tarifas";
    }

    private void normalizar(Tarifa tarifa) {
        if (tarifa.getNombre() != null) {
            tarifa.setNombre(tarifa.getNombre().trim());
        }
    }
}
