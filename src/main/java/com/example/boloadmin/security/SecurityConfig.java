package com.example.boloadmin.security;

import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de autenticación y autorización por rol.
 *
 * El UserDetailsService se declara aquí y consulta directamente UsuarioRepository:
 * no se crea una capa Service, de acuerdo con las restricciones del proyecto.
 * La seguridad se refuerza con @PreAuthorize en los controladores.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService boloAdminUserDetailsService(UsuarioRepository usuarios) {
        return correo -> {
            Usuario usuario = usuarios.findByCorreo(correo)
                    .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
            return User.withUsername(usuario.getCorreo())
                    .password(usuario.getClaveHash())
                    .authorities(usuario.getRol().getAuthority())
                    .disabled(!usuario.isActivo())
                    .build();
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/", "/login", "/registro", "/privacidad", "/terminos",
                        "/acceso-denegado", "/error",
                        "/css/**", "/js/**", "/images/**", "/webjars/**", "/favicon.ico", "/favicon.svg"
                ).permitAll()

                // Reservas: solo clientes. Recepción ve el panel agregado de reservas.
                .requestMatchers("/reservas", "/reservas/**").hasRole("CLIENTE")
                .requestMatchers("/recepcion/**").hasAnyRole("ADMIN_GENERAL", "RECEPCIONISTA")

                // Sprint 3: caja registra y consulta pagos; administración y
                // gerencia consultan reportes. El resto de roles no accede.
                .requestMatchers("/pagos", "/pagos/**")
                    .hasAnyRole("ADMIN_GENERAL", "CAJERO")
                .requestMatchers("/reportes", "/reportes/**")
                    .hasAnyRole("ADMIN_GENERAL", "GERENTE")

                // Sprint 2: clientes y reservas administrativas; turnos por coordinación.
                .requestMatchers("/clientes", "/clientes/**")
                    .hasAnyRole("ADMIN_GENERAL", "RECEPCIONISTA")
                .requestMatchers("/turnos", "/turnos/**")
                    .hasAnyRole("ADMIN_GENERAL", "COORDINADOR_PISTAS")
                .requestMatchers("/disponibilidad")
                    .hasAnyRole("ADMIN_GENERAL", "RECEPCIONISTA", "COORDINADOR_PISTAS", "CLIENTE")

                // Formularios de alta y edición: solo administrador general.
                .requestMatchers(HttpMethod.GET,
                        "/pistas/nueva", "/pistas/*/editar",
                        "/tarifas/nueva", "/tarifas/*/editar",
                        "/usuarios/nuevo", "/usuarios/*/editar"
                ).hasRole("ADMIN_GENERAL")

                // Cambio de estado: técnico solo MANTENIMIENTO (validado además en el controlador).
                .requestMatchers(HttpMethod.POST, "/pistas/*/estado")
                    .hasAnyRole("ADMIN_GENERAL", "TECNICO_MANTENIMIENTO")

                // Escrituras de maestros: solo administrador general.
                .requestMatchers(HttpMethod.POST, "/pistas", "/pistas/**")
                    .hasRole("ADMIN_GENERAL")
                .requestMatchers(HttpMethod.POST, "/tarifas", "/tarifas/**")
                    .hasRole("ADMIN_GENERAL")
                .requestMatchers("/usuarios", "/usuarios/**")
                    .hasRole("ADMIN_GENERAL")

                // Consultas de pistas: operativos y cliente (vista de disponibilidad).
                .requestMatchers(HttpMethod.GET, "/pistas", "/pistas/**")
                    .hasAnyRole(
                            "ADMIN_GENERAL", "RECEPCIONISTA", "COORDINADOR_PISTAS",
                            "TECNICO_MANTENIMIENTO", "CLIENTE"
                    )

                // Consultas de tarifas: admin, recepcionista, cajero y cliente; solo activas para los tres últimos.
                .requestMatchers(HttpMethod.GET, "/tarifas", "/tarifas/**")
                    .hasAnyRole("ADMIN_GENERAL", "RECEPCIONISTA", "CAJERO", "CLIENTE")

                // Perfil propio y resto de páginas autenticadas.
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard")
                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .exceptionHandling(exceptions -> exceptions
                .accessDeniedPage("/acceso-denegado")
            );

        return http.build();
    }
}
