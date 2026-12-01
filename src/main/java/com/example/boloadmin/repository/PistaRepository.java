package com.example.boloadmin.repository;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PistaRepository extends JpaRepository<Pista, Long> {

    Optional<Pista> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Pista> findByEstadoOrderByCodigo(PistaEstado estado);

    List<Pista> findByCodigoContainingIgnoreCaseOrDescripcionContainingIgnoreCase(
            String codigo, String descripcion);
}
