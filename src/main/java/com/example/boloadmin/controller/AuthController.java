package com.example.boloadmin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String login(
            @RequestParam(name = "error", required = false) String error,
            @RequestParam(name = "logout", required = false) String logout,
            @RequestParam(name = "registro", required = false) String registro,
            Model model) {
        model.addAttribute("loginError", error != null);
        model.addAttribute("logoutOk", logout != null);
        model.addAttribute("registroOk", registro != null);
        return "login";
    }

    @RequestMapping(value = "/acceso-denegado", method = {RequestMethod.GET, RequestMethod.POST})
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}
