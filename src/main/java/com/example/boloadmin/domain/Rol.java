package com.example.boloadmin.domain;

/**
 * Roles del sistema definidos en el plan de trabajo.
 * {@code authority} es el valor que Spring Security usa en las reglas hasRole/hasAnyRole.
 */
public enum Rol {
    ADMIN_GENERAL("ROLE_ADMIN_GENERAL", "Administrador general"),
    RECEPCIONISTA("ROLE_RECEPCIONISTA", "Recepcionista"),
    CAJERO("ROLE_CAJERO", "Cajero"),
    COORDINADOR_PISTAS("ROLE_COORDINADOR_PISTAS", "Coordinador de pistas"),
    TECNICO_MANTENIMIENTO("ROLE_TECNICO_MANTENIMIENTO", "Técnico de mantenimiento"),
    GERENTE("ROLE_GERENTE", "Gerente"),
    CLIENTE("ROLE_CLIENTE", "Cliente");

    private final String authority;
    private final String etiqueta;

    Rol(String authority, String etiqueta) {
        this.authority = authority;
        this.etiqueta = etiqueta;
    }

    public String getAuthority() {
        return authority;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
