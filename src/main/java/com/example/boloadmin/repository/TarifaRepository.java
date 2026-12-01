package com.example.boloadmin.repository;

import com.example.boloadmin.domain.Tarifa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TarifaRepository extends JpaRepository<Tarifa, Long> {

    List<Tarifa> findByActivaTrueOrderByNombreAsc();

    List<Tarifa> findByNombreContainingIgnoreCase(String nombre);
}
