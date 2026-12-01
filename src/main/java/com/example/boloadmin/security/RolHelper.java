package com.example.boloadmin.security;

import com.example.boloadmin.domain.Rol;
import org.springframework.security.core.Authentication;

/**
 * Utilidades estáticas para consultar el rol del usuario autenticado.
 * No es una capa Service: solo centraliza la comparación de authorities.
 */
public final class RolHelper {

    private RolHelper() {
    }

    public static boolean tieneRol(Authentication authentication, Rol rol) {
        if (authentication == null || rol == null) {
            return false;
        }
        String authority = rol.getAuthority();
        return authentication.getAuthorities().stream()
                .anyMatch(autoridad -> authority.equals(autoridad.getAuthority()));
    }

    public static boolean esAdministrador(Authentication authentication) {
        return tieneRol(authentication, Rol.ADMIN_GENERAL);
    }
}
