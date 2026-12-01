package com.example.boloadmin.repository;

import com.example.boloadmin.domain.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findByNombreContainingIgnoreCase(String nombre);

    List<Cliente> findByNombreContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrTelefonoContainingIgnoreCase(
            String nombre, String correo, String telefono);

    Optional<Cliente> findByUsuarioId(Long usuarioId);

    Optional<Cliente> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByNombreIgnoreCaseAndTelefonoIgnoreCase(String nombre, String telefono);
}
