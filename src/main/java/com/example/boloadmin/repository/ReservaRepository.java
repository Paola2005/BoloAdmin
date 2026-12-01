package com.example.boloadmin.repository;

import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByUsuarioIdOrderByFechaDescHoraInicioDesc(Long usuarioId);

    List<Reserva> findByClienteIdOrderByFechaDescHoraInicioDesc(Long clienteId);

    List<Reserva> findByEstadoOrderByFechaAscHoraInicioAsc(ReservaEstado estado);

    List<Reserva> findAllByOrderByFechaAscHoraInicioAsc();

    List<Reserva> findByFechaOrderByHoraInicioAsc(LocalDate fecha);

    List<Reserva> findByFechaBetweenOrderByFechaAscHoraInicioAsc(
            LocalDate fechaInicio, LocalDate fechaFin);

    long countByFechaBetween(LocalDate fechaInicio, LocalDate fechaFin);

    List<Reserva> findByPistaIdAndFechaAndEstadoOrderByHoraInicioAsc(
            Long pistaId, LocalDate fecha, ReservaEstado estado);

    List<Reserva> findByPistaIdAndFechaAndEstadoInOrderByHoraInicioAsc(
            Long pistaId, LocalDate fecha, Collection<ReservaEstado> estados);

    Optional<Reserva> findByIdAndUsuarioId(Long id, Long usuarioId);

    boolean existsByCodigo(String codigo);

    long countByEstado(ReservaEstado estado);

    /**
     * Devuelve las reservas activas de una pista que se solapan con el intervalo
     * solicitado. La comparación es estricta para permitir reservas
     * consecutivas: [15:00–16:00] y [16:00–17:00] no se cruzan.
     */
    @Query("""
            select r from Reserva r
            where r.pista.id = :pistaId
              and r.fecha = :fecha
              and r.estado in :estados
              and r.horaInicio < :horaFin
              and r.horaFin > :horaInicio
            order by r.horaInicio asc
            """)
    List<Reserva> findSolapes(
            @Param("pistaId") Long pistaId,
            @Param("fecha") LocalDate fecha,
            @Param("estados") Collection<ReservaEstado> estados,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin);

    /** Código legible y único. El índice UNIQUE de MySQL es la última barrera. */
    default String generarCodigoUnico() {
        String codigo;
        do {
            codigo = "RES-"
                    + UUID.randomUUID().toString().replace("-", "")
                            .substring(0, 10).toUpperCase(Locale.ROOT);
        } while (existsByCodigo(codigo));
        return codigo;
    }
}
