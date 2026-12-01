package com.example.boloadmin.repository;

import com.example.boloadmin.domain.Pago;
import com.example.boloadmin.domain.PagoEstado;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio de pagos. Todas las consultas con datos externos usan parámetros
 * nombrados o métodos derivados de Spring Data JPA (SDD-20).
 *
 * Los importes de caja solo incluyen pagos confirmados ({@code PAGADO}); los
 * abonos marcados como {@code PENDIENTE} no reducen el saldo de la reserva.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findAllByOrderByFechaPagoDesc();

    List<Pago> findByReservaIdOrderByFechaPagoDesc(Long reservaId);

    List<Pago> findByReservaCodigoContainingIgnoreCaseOrderByFechaPagoDesc(String codigo);

    long countByReservaId(Long reservaId);

    /** Pagos cuyo instante de registro cae en [inicio, fin). */
    @Query("""
            select p from Pago p
            where p.fechaPago >= :inicio and p.fechaPago < :fin
            order by p.fechaPago desc
            """)
    List<Pago> findEntre(@Param("inicio") LocalDateTime inicio,
                         @Param("fin") LocalDateTime fin);

    @Query("""
            select coalesce(sum(p.valor), 0) from Pago p
            where p.reserva.id = :reservaId and p.estado = :estado
            """)
    BigDecimal totalPorReserva(@Param("reservaId") Long reservaId,
                               @Param("estado") PagoEstado estado);

    @Query("""
            select coalesce(sum(p.valor), 0) from Pago p
            where p.fechaPago >= :inicio and p.fechaPago < :fin
              and p.estado = :estado
            """)
    BigDecimal totalEntre(@Param("inicio") LocalDateTime inicio,
                          @Param("fin") LocalDateTime fin,
                          @Param("estado") PagoEstado estado);

    @Query("select coalesce(sum(p.valor), 0) from Pago p where p.estado = :estado")
    BigDecimal totalGeneral(@Param("estado") PagoEstado estado);

    @Query("""
            select p.reserva.id, coalesce(sum(p.valor), 0)
            from Pago p
            where p.estado = :estado
            group by p.reserva.id
            """)
    List<Object[]> totalPorReservaAgrupado(@Param("estado") PagoEstado estado);
}
