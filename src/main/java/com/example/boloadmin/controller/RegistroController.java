package com.example.boloadmin.controller;

import com.example.boloadmin.controller.dto.RegistroClienteForm;
import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Registro público de clientes. Crea el Usuario con rol CLIENTE y su Cliente
 * vinculado, usando BCrypt y JPA. El rol nunca se toma del formulario.
 */
@Controller
public class RegistroController {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistroController(UsuarioRepository usuarioRepository,
                              ClienteRepository clienteRepository,
                              PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/registro")
    public String formulario(Model model) {
        if (!model.containsAttribute("registroForm")) {
            model.addAttribute("registroForm", new RegistroClienteForm());
        }
        return "registro";
    }

    @PostMapping("/registro")
    @Transactional
    public String registrar(@Valid @ModelAttribute("registroForm") RegistroClienteForm form,
                            BindingResult bindingResult,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "registro";
        }

        if (usuarioRepository.existsByCorreo(form.getCorreo())) {
            bindingResult.rejectValue("correo", "correo.duplicado",
                    "Ya existe una cuenta con ese correo.");
            return "registro";
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(form.getNombre());
        usuario.setCorreo(form.getCorreo());
        usuario.setClaveHash(passwordEncoder.encode(form.getClave()));
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);
        usuarioRepository.saveAndFlush(usuario);

        Cliente cliente = new Cliente();
        cliente.setNombre(form.getNombre());
        cliente.setCorreo(form.getCorreo());
        cliente.setTelefono(form.getTelefono());
        cliente.setUsuario(usuario);
        clienteRepository.saveAndFlush(cliente);

        redirectAttributes.addFlashAttribute("success",
                "Tu cuenta de cliente fue creada. Ahora puedes iniciar sesión y reservar.");
        return "redirect:/login?registro";
    }
}
