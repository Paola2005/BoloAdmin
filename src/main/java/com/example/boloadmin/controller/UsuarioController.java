package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.UsuarioForm;
import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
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
@RequestMapping("/usuarios")
@PreAuthorize("hasRole('ADMIN_GENERAL')")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String listado(@RequestParam(name = "q", required = false) String q, Model model) {
        String filtro = q == null ? "" : q.trim();
        List<Usuario> usuarios = filtro.isEmpty()
                ? usuarioRepository.findAll(Sort.by("nombre"))
                : usuarioRepository.findByNombreContainingIgnoreCase(filtro);

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("q", filtro);
        return "usuarios/list";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioForm());
        cargarRoles(model);
        return "usuarios/form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute UsuarioForm form,
                        BindingResult bindingResult,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        validarClave(form, bindingResult, true);
        validarCorreo(form, bindingResult);

        if (bindingResult.hasErrors()) {
            model.addAttribute("usuarioForm", form);
            cargarRoles(model);
            return "usuarios/form";
        }

        Usuario usuario = new Usuario();
        aplicarDatos(usuario, form);
        usuario.setClaveHash(passwordEncoder.encode(form.getPassword()));
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("success", "El usuario " + usuario.getCorreo() + " fue creado.");
        return "redirect:/usuarios";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Usuario> usuario = usuarioRepository.findById(id);
        if (usuario.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario solicitado.");
            return "redirect:/usuarios";
        }

        model.addAttribute("usuarioForm", aFormulario(usuario.get()));
        cargarRoles(model);
        return "usuarios/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute UsuarioForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Optional<Usuario> existente = usuarioRepository.findById(id);
        if (existente.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario solicitado.");
            return "redirect:/usuarios";
        }

        form.setId(id);
        validarClave(form, bindingResult, false);
        validarCorreo(form, bindingResult);

        if (bindingResult.hasErrors()) {
            model.addAttribute("usuarioForm", form);
            cargarRoles(model);
            return "usuarios/form";
        }

        Usuario usuario = existente.get();
        aplicarDatos(usuario, form);
        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            usuario.setClaveHash(passwordEncoder.encode(form.getPassword()));
        }
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("success", "El usuario " + usuario.getCorreo() + " fue actualizado.");
        return "redirect:/usuarios";
    }

    private void aplicarDatos(Usuario usuario, UsuarioForm form) {
        usuario.setNombre(form.getNombre().trim());
        usuario.setCorreo(form.getCorreo().trim().toLowerCase());
        usuario.setRol(form.getRol());
        usuario.setActivo(form.isActivo());
    }

    private UsuarioForm aFormulario(Usuario usuario) {
        UsuarioForm form = new UsuarioForm();
        form.setId(usuario.getId());
        form.setNombre(usuario.getNombre());
        form.setCorreo(usuario.getCorreo());
        form.setRol(usuario.getRol());
        form.setActivo(usuario.isActivo());
        return form;
    }

    private void validarClave(UsuarioForm form, BindingResult bindingResult, boolean obligatoria) {
        String clave = form.getPassword();
        if (obligatoria && (clave == null || clave.isBlank())) {
            bindingResult.rejectValue("password", "password.obligatoria", "La clave es obligatoria");
        } else if (clave != null && !clave.isBlank() && clave.length() < 8) {
            bindingResult.rejectValue("password", "password.corta", "La clave debe tener al menos 8 caracteres");
        }
    }

    private void validarCorreo(UsuarioForm form, BindingResult bindingResult) {
        if (form.getCorreo() == null || form.getCorreo().isBlank() || bindingResult.hasFieldErrors("correo")) {
            return;
        }
        String correo = form.getCorreo().trim().toLowerCase();
        boolean duplicado = form.getId() == null
                ? usuarioRepository.existsByCorreo(correo)
                : usuarioRepository.findByCorreo(correo)
                        .map(otro -> !otro.getId().equals(form.getId()))
                        .orElse(false);
        if (duplicado) {
            bindingResult.rejectValue("correo", "correo.duplicado", "Ya existe un usuario con ese correo");
        }
    }

    private void cargarRoles(Model model) {
        model.addAttribute("roles", Rol.values());
    }
}
