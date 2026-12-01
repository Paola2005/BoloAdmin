package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.ClienteForm;
import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.ReservaRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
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

/**
 * Gestión administrativa de clientes (SDD-05).
 * El controlador habla directamente con repositorios JPA: no hay capa Service.
 */
@Controller
@RequestMapping("/clientes")
@PreAuthorize("hasAnyRole('ADMIN_GENERAL','RECEPCIONISTA')")
public class ClienteController {

    private final ClienteRepository clienteRepository;
    private final ReservaRepository reservaRepository;

    public ClienteController(ClienteRepository clienteRepository,
                             ReservaRepository reservaRepository) {
        this.clienteRepository = clienteRepository;
        this.reservaRepository = reservaRepository;
    }

    @GetMapping
    public String listado(@RequestParam(name = "q", required = false) String q,
                          Model model) {
        String filtro = q == null ? "" : q.trim();
        List<Cliente> clientes = filtro.isEmpty()
                ? clienteRepository.findAll(org.springframework.data.domain.Sort.by("nombre"))
                : clienteRepository
                        .findByNombreContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrTelefonoContainingIgnoreCase(
                                filtro, filtro, filtro);

        model.addAttribute("clientes", clientes);
        model.addAttribute("q", filtro);
        return "clientes/list";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("clienteForm", new ClienteForm());
        model.addAttribute("actionUrl", "/clientes");
        return "clientes/form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("clienteForm") ClienteForm form,
                        BindingResult bindingResult,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        validarDuplicado(form, null, bindingResult);
        if (bindingResult.hasErrors()) {
            model.addAttribute("clienteForm", form);
            model.addAttribute("actionUrl", "/clientes");
            return "clientes/form";
        }

        Cliente cliente = new Cliente();
        aplicarFormulario(cliente, form);
        clienteRepository.saveAndFlush(cliente);

        redirectAttributes.addFlashAttribute("success",
                "El cliente " + cliente.getNombre() + " fue registrado correctamente.");
        return "redirect:/clientes/" + cliente.getId();
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Cliente cliente = clienteRepository.findById(id).orElse(null);
        if (cliente == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el cliente solicitado.");
            return "redirect:/clientes";
        }

        model.addAttribute("cliente", cliente);
        model.addAttribute("reservas",
                reservaRepository.findByClienteIdOrderByFechaDescHoraInicioDesc(id));
        return "clientes/detalle";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        Cliente cliente = clienteRepository.findById(id).orElse(null);
        if (cliente == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el cliente solicitado.");
            return "redirect:/clientes";
        }

        ClienteForm form = new ClienteForm();
        form.setNombre(cliente.getNombre());
        form.setTelefono(cliente.getTelefono());
        form.setCorreo(cliente.getCorreo());
        model.addAttribute("clienteForm", form);
        model.addAttribute("clienteId", id);
        model.addAttribute("actionUrl", "/clientes/" + id);
        return "clientes/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("clienteForm") ClienteForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Cliente cliente = clienteRepository.findById(id).orElse(null);
        if (cliente == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el cliente solicitado.");
            return "redirect:/clientes";
        }

        validarDuplicado(form, id, bindingResult);
        if (bindingResult.hasErrors()) {
            model.addAttribute("clienteForm", form);
            model.addAttribute("clienteId", id);
            model.addAttribute("actionUrl", "/clientes/" + id);
            return "clientes/form";
        }

        aplicarFormulario(cliente, form);
        clienteRepository.saveAndFlush(cliente);

        redirectAttributes.addFlashAttribute("success",
                "Los datos de " + cliente.getNombre() + " fueron actualizados.");
        return "redirect:/clientes/" + id;
    }

    private void aplicarFormulario(Cliente cliente, ClienteForm form) {
        cliente.setNombre(form.getNombre());
        cliente.setTelefono(form.getTelefono());
        cliente.setCorreo(form.getCorreo());
    }

    private void validarDuplicado(ClienteForm form, Long idExcluido, BindingResult bindingResult) {
        if (form.getCorreo() != null && !form.getCorreo().isBlank()) {
            clienteRepository.findByCorreoIgnoreCase(form.getCorreo())
                    .filter(otro -> idExcluido == null || !otro.getId().equals(idExcluido))
                    .ifPresent(otro -> bindingResult.rejectValue("correo", "correo.duplicado",
                            "Ya existe un cliente con ese correo."));
            return;
        }
        if (form.getTelefono() != null && clienteRepository
                .existsByNombreIgnoreCaseAndTelefonoIgnoreCase(form.getNombre(), form.getTelefono())) {
            boolean esElMismo = idExcluido != null && clienteRepository.findById(idExcluido)
                    .map(otro -> form.getNombre().equalsIgnoreCase(otro.getNombre())
                            && form.getTelefono().equalsIgnoreCase(otro.getTelefono()))
                    .orElse(false);
            if (!esElMismo) {
                bindingResult.rejectValue("telefono", "cliente.duplicado",
                        "Ya existe un cliente con ese nombre y teléfono.");
            }
        }
    }
}
