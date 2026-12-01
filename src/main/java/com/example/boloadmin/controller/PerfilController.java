package com.example.boloadmin.controller;

import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.UsuarioRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Consulta del propio usuario autenticado. No acepta identificadores por URL,
 * de modo que ningún usuario puede consultar el perfil de otra persona.
 */
@Controller
@PreAuthorize("isAuthenticated()")
public class PerfilController {

    private final UsuarioRepository usuarioRepository;

    public PerfilController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/mi-perfil")
    public String miPerfil(Authentication authentication, Model model,
                           RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByCorreo(authentication.getName()).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Tu cuenta ya no existe en la base de datos. Vuelve a iniciar sesión.");
            return "redirect:/login";
        }

        model.addAttribute("usuario", usuario);
        return "perfil/mi-perfil";
    }
}
