package com.example.boloadmin.controller;

import com.example.boloadmin.domain.PagoEstado;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.repository.PagoRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import com.example.boloadmin.security.RolHelper;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final UsuarioRepository usuarioRepository;
    private final PistaRepository pistaRepository;
    private final TarifaRepository tarifaRepository;
    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;

    public DashboardController(UsuarioRepository usuarioRepository,
                               PistaRepository pistaRepository,
                               TarifaRepository tarifaRepository,
                               PagoRepository pagoRepository,
                               ReservaRepository reservaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.pistaRepository = pistaRepository;
        this.tarifaRepository = tarifaRepository;
        this.pagoRepository = pagoRepository;
        this.reservaRepository = reservaRepository;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("isAuthenticated()")
    public String dashboard(Authentication authentication, Model model) {
        boolean administrador = RolHelper.esAdministrador(authentication);
        boolean gerente = RolHelper.tieneRol(authentication, Rol.GERENTE);
        boolean recepcionista = RolHelper.tieneRol(authentication, Rol.RECEPCIONISTA);
        boolean cajero = RolHelper.tieneRol(authentication, Rol.CAJERO);
        boolean tecnico = RolHelper.tieneRol(authentication, Rol.TECNICO_MANTENIMIENTO);
        boolean coordinador = RolHelper.tieneRol(authentication, Rol.COORDINADOR_PISTAS);
        boolean operativoPistas = coordinador || tecnico;
        boolean cliente = RolHelper.tieneRol(authentication, Rol.CLIENTE);

        long totalUsuarios = 0;
        long usuariosActivos = 0;
        long totalPistas = 0;
        long pistasDisponibles = 0;
        long totalTarifasActivas = 0;
        List<Pista> pistas = List.of();
        List<Tarifa> tarifasActivas = List.of();

        if (administrador) {
            totalUsuarios = usuarioRepository.count();
            usuariosActivos = usuarioRepository.countByActivoTrue();
            List<Pista> todas = pistaRepository.findAll(Sort.by("codigo"));
            totalPistas = todas.size();
            pistasDisponibles = todas.stream()
                    .filter(pista -> pista.getEstado() == PistaEstado.DISPONIBLE)
                    .count();
            pistas = todas;
            tarifasActivas = tarifaRepository.findByActivaTrueOrderByNombreAsc();
            totalTarifasActivas = tarifasActivas.size();
        } else if (gerente) {
            // Indicadores agregados, sin listados operativos ni datos de usuarios.
            totalUsuarios = usuarioRepository.count();
            usuariosActivos = usuarioRepository.countByActivoTrue();
            List<Pista> todas = pistaRepository.findAll();
            totalPistas = todas.size();
            pistasDisponibles = todas.stream()
                    .filter(pista -> pista.getEstado() == PistaEstado.DISPONIBLE)
                    .count();
            totalTarifasActivas = tarifaRepository.findByActivaTrueOrderByNombreAsc().size();
        } else if (recepcionista || operativoPistas || cliente) {
            List<Pista> visibles = cliente
                    ? pistaRepository.findByEstadoOrderByCodigo(PistaEstado.DISPONIBLE)
                    : pistaRepository.findAll(Sort.by("codigo"));
            pistasDisponibles = visibles.size();
            totalPistas = visibles.size();
            pistas = visibles;
        }

        if (administrador || recepcionista || cajero || cliente) {
            tarifasActivas = tarifaRepository.findByActivaTrueOrderByNombreAsc();
            totalTarifasActivas = tarifasActivas.size();
        }

        long totalPagos = 0;
        BigDecimal totalRecaudado = BigDecimal.ZERO;
        long reservasPagadas = 0;
        long reservasPendientesPago = 0;

        if (administrador || gerente || cajero) {
            totalPagos = pagoRepository.count();
            totalRecaudado = nz(pagoRepository.totalGeneral(PagoEstado.PAGADO));

            Map<Long, BigDecimal> pagosPorReserva = new HashMap<>();
            for (Object[] fila : pagoRepository.totalPorReservaAgrupado(PagoEstado.PAGADO)) {
                pagosPorReserva.put(((Number) fila[0]).longValue(), comoDecimal(fila[1]));
            }
            for (Reserva reserva : reservaRepository.findAll()) {
                if (reserva.getEstado() == ReservaEstado.CANCELADA) {
                    continue;
                }
                BigDecimal total = reserva.getTarifa() == null
                        || reserva.getTarifa().getPrecio() == null
                        ? BigDecimal.ZERO : reserva.getTarifa().getPrecio();
                BigDecimal pagado = pagosPorReserva.getOrDefault(reserva.getId(), BigDecimal.ZERO);
                if (pagado.compareTo(total) >= 0) {
                    reservasPagadas++;
                } else {
                    reservasPendientesPago++;
                }
            }
        }

        model.addAttribute("totalUsuarios", totalUsuarios);
        model.addAttribute("usuariosActivos", usuariosActivos);
        model.addAttribute("totalPistas", totalPistas);
        model.addAttribute("pistasDisponibles", pistasDisponibles);
        model.addAttribute("totalTarifasActivas", totalTarifasActivas);
        model.addAttribute("totalPagos", totalPagos);
        model.addAttribute("totalRecaudado", totalRecaudado);
        model.addAttribute("reservasPagadas", reservasPagadas);
        model.addAttribute("reservasPendientesPago", reservasPendientesPago);
        model.addAttribute("pistas", pistas);
        model.addAttribute("tarifasActivas", tarifasActivas);
        model.addAttribute("usuarioAutenticado", authentication.getName());
        model.addAttribute("rolVista", etiquetaRol(administrador, gerente, recepcionista,
                cajero, coordinador, tecnico, cliente));

        return "dashboard";
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private BigDecimal comoDecimal(Object valor) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor instanceof BigDecimal decimal) {
            return decimal;
        }
        if (valor instanceof Number numero) {
            return new BigDecimal(numero.toString());
        }
        return new BigDecimal(valor.toString());
    }

    private String etiquetaRol(boolean administrador, boolean gerente, boolean recepcionista,
                               boolean cajero, boolean coordinador, boolean tecnico, boolean cliente) {
        if (administrador) {
            return "Panel de control total";
        }
        if (gerente) {
            return "Panel de indicadores";
        }
        if (recepcionista) {
            return "Panel de recepción";
        }
        if (cajero) {
            return "Panel de caja";
        }
        if (tecnico) {
            return "Panel técnico";
        }
        if (coordinador) {
            return "Panel de coordinación de pistas";
        }
        if (cliente) {
            return "Portal del cliente";
        }
        return "Panel";
    }
}
