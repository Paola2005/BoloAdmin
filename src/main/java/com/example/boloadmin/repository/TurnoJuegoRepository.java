package com.example.boloadmin.repository;

import com.example.boloadmin.domain.TurnoEstado;
import com.example.boloadmin.domain.TurnoJuego;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TurnoJuegoRepository extends JpaRepository<TurnoJuego, Long> {

    Optional<TurnoJuego> findByReservaId(Long reservaId);

    List<TurnoJuego> findAllByOrderByHoraInicioRealDesc();

    long countByEstado(TurnoEstado estado);
}
