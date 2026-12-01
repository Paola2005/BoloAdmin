package com.example.boloadmin;

import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.MedioPago;
import com.example.boloadmin.domain.Pago;
import com.example.boloadmin.domain.PagoEstado;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.PagoRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Sprint 3: 15 escenarios obligatorios de pagos, reportes, RBAC y persistencia.
 *
 * Las pruebas se ejecutan contra MySQL real (boloadmin_test). Cada método está
 * envuelto en una transacción y hace flush/clear para comprobar que los datos
 * salen del contexto de persistencia y se vuelven a leer desde la base.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Sprint3Tests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PistaRepository pistaRepository;

    @Autowired
    private TarifaRepository tarifaRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("SPRINT3-01 | Registrar un pago válido con fecha automática")
    void pagoValidoSeRegistraConFechaAutomatica() throws Exception {
        Reserva reserva = crearReservaDePrueba("01");
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        LocalDateTime antes = LocalDateTime.now().minusSeconds(5);

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", "20000.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/reserva/" + reserva.getId()));

        entityManager.flush();
        entityManager.clear();

        List<Pago> pagos = pagoRepository.findByReservaIdOrderByFechaPagoDesc(reserva.getId());
        assertThat(pagos).hasSize(1);
        Pago pago = pagos.get(0);
        assertThat(pago.getValor()).isEqualByComparingTo("20000.00");
        assertThat(pago.getMedioPago()).isEqualTo(MedioPago.EFECTIVO);
        assertThat(pago.getFechaPago()).isNotNull();
        assertThat(pago.getFechaPago()).isBetween(antes, LocalDateTime.now().plusSeconds(5));
        assertThat(pago.getReserva().getId()).isEqualTo(reserva.getId());
    }

    @Test
    @DisplayName("SPRINT3-02 | Rechazar un pago con valor cero")
    void pagoCeroEsRechazado() throws Exception {
        Reserva reserva = crearReservaDePrueba("02");
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        long totalAntes = pagoRepository.count();

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", "0.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "valor"))
                .andExpect(content().string(containsString("mayor que cero")));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.count()).isEqualTo(totalAntes);
    }

    @Test
    @DisplayName("SPRINT3-03 | Rechazar un pago negativo")
    void pagoNegativoEsRechazado() throws Exception {
        Reserva reserva = crearReservaDePrueba("03");
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        long totalAntes = pagoRepository.count();

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", "-5000.00")
                        .param("medioPago", "TARJETA"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "valor"))
                .andExpect(content().string(containsString("mayor que cero")));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.count()).isEqualTo(totalAntes);
    }

    @Test
    @DisplayName("SPRINT3-04 | Registrar un pago asociado a una reserva existente")
    void pagoAsociadoAReservaExistenteSeConsulta() throws Exception {
        Reserva reserva = crearReservaDePrueba("04");
        Pago pago = registrarPago(reserva, "15000.00", MedioPago.TRANSFERENCIA);

        assertThat(pago.getReserva().getId()).isEqualTo(reserva.getId());
        assertThat(reservaRepository.findById(reserva.getId())).isPresent();

        mockMvc.perform(get("/pagos/reserva/" + reserva.getId())
                        .session(sesionComo("cajero@boloadmin.test", "caja123")))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/reserva"))
                .andExpect(model().attributeExists("reserva", "pagos", "saldoPendiente"))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andExpect(content().string(containsString("Pagos registrados")));
    }

    @Test
    @DisplayName("SPRINT3-05 | Rechazar un pago sin reserva o con reserva inexistente")
    void pagoSinReservaEsRechazado() throws Exception {
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        long totalAntes = pagoRepository.count();

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("valor", "10000.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "reservaId"));

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", "999999999")
                        .param("valor", "10000.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "reservaId"))
                .andExpect(content().string(containsString("Selecciona una reserva registrada")));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.count()).isEqualTo(totalAntes);
    }

    @Test
    @DisplayName("SPRINT3-06 | Consultar todos los pagos registrados")
    void listadoDePagosMuestraRegistros() throws Exception {
        Reserva reserva = crearReservaDePrueba("06");
        registrarPago(reserva, "12000.00", MedioPago.TARJETA);

        MvcResult resultado = mockMvc.perform(get("/pagos")
                        .session(sesionComo("cajero@boloadmin.test", "caja123")))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/list"))
                .andExpect(model().attributeExists("pagos"))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andExpect(content().string(containsString("Tarjeta")))
                .andReturn();

        List<?> pagos = (List<?>) resultado.getModelAndView().getModel().get("pagos");
        assertThat(pagos).isNotEmpty();
    }

    @Test
    @DisplayName("SPRINT3-07 | Consultar los pagos de una reserva específica")
    void pagosPorReservaMuestranDetalle() throws Exception {
        Reserva reserva = crearReservaDePrueba("07");
        registrarPago(reserva, "10000.00", MedioPago.EFECTIVO);
        registrarPago(reserva, "5000.00", MedioPago.TARJETA);

        MvcResult resultado = mockMvc.perform(get("/pagos/reserva/" + reserva.getId())
                        .session(sesionComo("cajero@boloadmin.test", "caja123")))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/reserva"))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andExpect(content().string(containsString("Abono parcial")))
                .andReturn();

        List<?> pagos = (List<?>) resultado.getModelAndView().getModel().get("pagos");
        assertThat(pagos).hasSize(2);
        BigDecimal pagado = (BigDecimal) resultado.getModelAndView().getModel().get("totalPagado");
        assertThat(pagado).isEqualByComparingTo("15000.00");
    }

    @Test
    @DisplayName("SPRINT3-08 | Calcular saldo pendiente con abonos parciales y bloquear sobrepago")
    void saldoPendienteConAbonosParciales() throws Exception {
        Reserva reserva = crearReservaDePrueba("08");
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        registrarPago(reserva, "20000.00", MedioPago.EFECTIVO);

        MvcResult parcial = mockMvc.perform(get("/pagos/reserva/" + reserva.getId()).session(cajero))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal saldoParcial = (BigDecimal) parcial.getModelAndView().getModel().get("saldoPendiente");
        assertThat(saldoParcial).isEqualByComparingTo("25000.00");
        assertThat(parcial.getModelAndView().getModel().get("estadoPago")).isEqualTo("Abono parcial");

        registrarPago(reserva, "25000.00", MedioPago.TRANSFERENCIA);

        MvcResult pagada = mockMvc.perform(get("/pagos/reserva/" + reserva.getId()).session(cajero))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal saldoFinal = (BigDecimal) pagada.getModelAndView().getModel().get("saldoPendiente");
        assertThat(saldoFinal).isEqualByComparingTo("0.00");
        assertThat(pagada.getModelAndView().getModel().get("estadoPago")).isEqualTo("Pagada");

        long pagosAntes = pagoRepository.count();
        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", "1.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "valor"))
                .andExpect(content().string(containsString("ya está pagada")));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.count()).isEqualTo(pagosAntes);
    }

    @Test
    @DisplayName("SPRINT3-09 | Consultar ingresos por una fecha específica")
    void ingresosPorFecha() throws Exception {
        Reserva reserva = crearReservaDePrueba("09");
        Pago pago = registrarPago(reserva, "18000.00", MedioPago.EFECTIVO);
        LocalDate hoy = pago.getFechaPago().toLocalDate();

        MvcResult resultado = mockMvc.perform(get("/reportes/ingresos")
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/ingresos"))
                .andExpect(model().attributeExists("totalIngresos", "pagos"))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andReturn();

        BigDecimal total = (BigDecimal) resultado.getModelAndView().getModel().get("totalIngresos");
        assertThat(total).isEqualByComparingTo("18000.00");
    }

    @Test
    @DisplayName("SPRINT3-10 | Consultar ingresos por rango de fechas y excluir fuera del rango")
    void ingresosPorRango() throws Exception {
        Reserva reservaHoy = crearReservaDePrueba("10A");
        registrarPago(reservaHoy, "20000.00", MedioPago.EFECTIVO);

        Reserva reservaAntigua = crearReservaDePrueba("10B");
        registrarPagoDirecto(reservaAntigua, "15000.00",
                LocalDate.now().minusDays(5).atTime(12, 0), MedioPago.TARJETA);

        LocalDate hoy = LocalDate.now();
        LocalDate haceCinco = hoy.minusDays(5);

        MvcResult soloHoy = mockMvc.perform(get("/reportes/ingresos")
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal totalHoy = (BigDecimal) soloHoy.getModelAndView().getModel().get("totalIngresos");
        assertThat(totalHoy).isEqualByComparingTo("20000.00");

        MvcResult rango = mockMvc.perform(get("/reportes/ingresos")
                        .param("desde", haceCinco.toString())
                        .param("hasta", hoy.toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal totalRango = (BigDecimal) rango.getModelAndView().getModel().get("totalIngresos");
        assertThat(totalRango).isEqualByComparingTo("35000.00");
    }

    @Test
    @DisplayName("SPRINT3-11 | Generar reporte de reservas con estado y total")
    void reporteReservas() throws Exception {
        Reserva reserva = crearReservaDePrueba("11");
        registrarPago(reserva, "10000.00", MedioPago.EFECTIVO);
        LocalDate fecha = reserva.getFecha();

        MvcResult resultado = mockMvc.perform(get("/reportes/reservas")
                        .param("desde", fecha.toString())
                        .param("hasta", fecha.toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/reservas"))
                .andExpect(model().attributeExists("filasReservas", "totalReservas"))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andExpect(content().string(containsString(reserva.getPista().getCodigo())))
                .andExpect(content().string(containsString("Confirmada")))
                .andExpect(content().string(containsString("Pendiente")))
                .andReturn();

        List<?> filas = (List<?>) resultado.getModelAndView().getModel().get("filasReservas");
        assertThat(filas).isNotEmpty();
        assertThat((Integer) resultado.getModelAndView().getModel().get("totalReservas"))
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("SPRINT3-12 | Generar reporte de ocupación con pistas y reservas reales")
    void reporteOcupacion() throws Exception {
        Reserva reserva = crearReservaDePrueba("12");
        LocalDate fecha = reserva.getFecha();

        MvcResult resultado = mockMvc.perform(get("/reportes/ocupacion")
                        .param("desde", fecha.toString())
                        .param("hasta", fecha.toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/ocupacion"))
                .andExpect(model().attributeExists("totalPistas", "pistasDisponiblesReporte",
                        "pistasOcupadasReporte", "pistasFueraServicioReporte"))
                .andExpect(content().string(containsString("Pistas registradas")))
                .andExpect(content().string(containsString("Pistas disponibles")))
                .andExpect(content().string(containsString("Pistas ocupadas")))
                .andExpect(content().string(containsString("Fuera de servicio")))
                .andExpect(content().string(containsString(reserva.getPista().getCodigo())))
                .andExpect(content().string(containsString(reserva.getCodigo())))
                .andReturn();

        assertThat((Integer) resultado.getModelAndView().getModel().get("totalPistas"))
                .isGreaterThan(0);
        assertThat((Long) resultado.getModelAndView().getModel().get("pistasDisponiblesReporte"))
                .isGreaterThanOrEqualTo(1L);
    }

    @Test
    @DisplayName("SPRINT3-13 | Denegar pagos y reportes a roles sin permisos")
    void accesoSinPermisos() throws Exception {
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        MockHttpSession gerente = sesionComo("gerente@boloadmin.test", "gerente123");
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");
        MockHttpSession admin = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(get("/pagos").session(recepcion)).andExpect(status().isForbidden());
        mockMvc.perform(get("/pagos").session(gerente)).andExpect(status().isForbidden());
        mockMvc.perform(get("/pagos").session(cliente)).andExpect(status().isForbidden());
        mockMvc.perform(get("/reportes/ingresos").session(recepcion)).andExpect(status().isForbidden());
        mockMvc.perform(get("/reportes/ingresos").session(cajero)).andExpect(status().isForbidden());
        mockMvc.perform(get("/reportes/reservas").session(cliente)).andExpect(status().isForbidden());

        mockMvc.perform(get("/pagos").session(cajero)).andExpect(status().isOk());
        mockMvc.perform(get("/pagos").session(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/reportes/ingresos").session(gerente)).andExpect(status().isOk());
        mockMvc.perform(get("/reportes/ocupacion").session(admin)).andExpect(status().isOk());

        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(recepcion)
                        .param("reservaId", "1")
                        .param("valor", "1000.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SPRINT3-14 | Los pagos persisten y se vuelven a leer desde la base")
    void persistenciaTrasRecargarContexto() throws Exception {
        Reserva reserva = crearReservaDePrueba("14");
        Pago pago = registrarPago(reserva, "13000.00", MedioPago.TRANSFERENCIA);
        Long pagoId = pago.getId();
        Long reservaId = reserva.getId();

        entityManager.flush();
        entityManager.clear();

        Pago recargado = pagoRepository.findById(pagoId).orElseThrow();
        assertThat(recargado.getValor()).isEqualByComparingTo("13000.00");
        assertThat(recargado.getMedioPago()).isEqualTo(MedioPago.TRANSFERENCIA);
        assertThat(recargado.getReserva().getId()).isEqualTo(reservaId);
        assertThat(reservaRepository.findById(reservaId)).isPresent();

        mockMvc.perform(get("/pagos/reserva/" + reservaId)
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("13000")));
    }

    @Test
    @DisplayName("SPRINT3-15 | Los módulos de los sprints 1 y 2 siguen funcionando")
    void sprintsAnterioresSiguenFuncionando() throws Exception {
        Reserva reserva = crearReservaDePrueba("15");
        MockHttpSession admin = sesionComo("admin@boloadmin.test", "admin123");
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        MockHttpSession coordinador = sesionComo("coordinador@boloadmin.test", "coord123");
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");

        mockMvc.perform(get("/dashboard").session(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/pistas").session(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/tarifas").session(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/clientes").session(recepcion)).andExpect(status().isOk());
        mockMvc.perform(get("/recepcion/reservas").session(recepcion)).andExpect(status().isOk());
        mockMvc.perform(get("/recepcion/reservas/" + reserva.getId()).session(recepcion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(reserva.getCodigo())));
        mockMvc.perform(get("/disponibilidad").session(cliente)).andExpect(status().isOk());
        mockMvc.perform(get("/reservas").session(cliente)).andExpect(status().isOk());
        mockMvc.perform(get("/turnos").session(coordinador)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("AUDIT-01 | El cajero marca un abono como PENDIENTE y luego lo confirma")
    void cajeroMarcaAbonoComoPendienteYConfirma() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD01");
        Pago pago = registrarPago(reserva, "20000.00", MedioPago.EFECTIVO);
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");

        mockMvc.perform(post("/pagos/" + pago.getId() + "/estado")
                        .with(csrf()).session(cajero)
                        .param("estado", "PENDIENTE"))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.findById(pago.getId()).orElseThrow().getEstado())
                .isEqualTo(PagoEstado.PENDIENTE);

        MvcResult pendiente = mockMvc.perform(get("/pagos/reserva/" + reserva.getId())
                        .session(cajero))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal saldoPendiente = (BigDecimal) pendiente.getModelAndView().getModel().get("saldoPendiente");
        assertThat(saldoPendiente).isEqualByComparingTo("45000.00");
        assertThat(pendiente.getModelAndView().getModel().get("estadoPago")).isEqualTo("Pendiente");

        mockMvc.perform(post("/pagos/" + pago.getId() + "/estado")
                        .with(csrf()).session(cajero)
                        .param("estado", "PAGADO"))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.findById(pago.getId()).orElseThrow().getEstado())
                .isEqualTo(PagoEstado.PAGADO);

        MvcResult confirmado = mockMvc.perform(get("/pagos/reserva/" + reserva.getId())
                        .session(cajero))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal saldoConfirmado = (BigDecimal) confirmado.getModelAndView().getModel().get("saldoPendiente");
        assertThat(saldoConfirmado).isEqualByComparingTo("25000.00");
        assertThat(confirmado.getModelAndView().getModel().get("estadoPago")).isEqualTo("Abono parcial");
    }

    @Test
    @DisplayName("AUDIT-02 | Solo cajero y administrador cambian el estado del abono")
    void soloCajeroYAdminCambianEstadoDelAbono() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD02");
        Pago pago = registrarPago(reserva, "10000.00", MedioPago.TARJETA);
        String url = "/pagos/" + pago.getId() + "/estado";

        mockMvc.perform(post(url).with(csrf())
                        .session(sesionComo("gerente@boloadmin.test", "gerente123"))
                        .param("estado", "PENDIENTE"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).with(csrf())
                        .session(sesionComo("recepcion@boloadmin.test", "recep123"))
                        .param("estado", "PENDIENTE"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).with(csrf())
                        .session(sesionComo("cliente@boloadmin.test", "cliente123"))
                        .param("estado", "PENDIENTE"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).with(csrf())
                        .session(sesionComo("admin@boloadmin.test", "admin123"))
                        .param("estado", "PENDIENTE"))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.findById(pago.getId()).orElseThrow().getEstado())
                .isEqualTo(PagoEstado.PENDIENTE);
    }

    @Test
    @DisplayName("AUDIT-03 | Confirmar un abono que supera el total es rechazado")
    void confirmarAbonoQueSuperaTotalEsRechazado() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD03");
        Pago primero = registrarPago(reserva, "20000.00", MedioPago.EFECTIVO);
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");

        mockMvc.perform(post("/pagos/" + primero.getId() + "/estado")
                        .with(csrf()).session(cajero).param("estado", "PENDIENTE"))
                .andExpect(status().is3xxRedirection());
        Pago segundo = registrarPago(reserva, "30000.00", MedioPago.TRANSFERENCIA);
        assertThat(segundo.getEstado()).isEqualTo(PagoEstado.PAGADO);

        mockMvc.perform(post("/pagos/" + primero.getId() + "/estado")
                        .with(csrf()).session(cajero).param("estado", "PAGADO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.findById(primero.getId()).orElseThrow().getEstado())
                .isEqualTo(PagoEstado.PENDIENTE);
    }

    @Test
    @DisplayName("AUDIT-04 | No se registran pagos sobre reservas finalizadas")
    void pagoSobreReservaFinalizadaEsRechazado() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD04");
        reserva.setEstado(ReservaEstado.FINALIZADA);
        reservaRepository.saveAndFlush(reserva);
        entityManager.flush();
        entityManager.clear();

        long antes = pagoRepository.count();
        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(sesionComo("cajero@boloadmin.test", "caja123"))
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", "10000.00")
                        .param("medioPago", "EFECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/form"))
                .andExpect(model().attributeHasFieldErrors("pagoForm", "reservaId"));

        entityManager.flush();
        entityManager.clear();
        assertThat(pagoRepository.count()).isEqualTo(antes);
    }

    @Test
    @DisplayName("AUDIT-05 | Reporte con solo 'hasta' incluye el histórico anterior")
    void reporteConSoloHastaIncluyeHistorial() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD05");
        registrarPagoDirecto(reserva, "15000.00",
                LocalDate.now().minusDays(5).atTime(10, 0), MedioPago.TARJETA);

        MvcResult resultado = mockMvc.perform(get("/reportes/ingresos")
                        .param("hasta", LocalDate.now().toString())
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal total = (BigDecimal) resultado.getModelAndView().getModel().get("totalIngresos");
        assertThat(total).isEqualByComparingTo("15000.00");
    }

    @Test
    @DisplayName("AUDIT-06 | Disponibilidad no expone código ni titular de reservas ajenas")
    void disponibilidadNoExponeDatosAjenos() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente titular = crearCliente("Titular Privado " + sufijo, telefonoUnico(),
                "aud.priv." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-AUD-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Aud " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(180);
        Reserva reserva = crearReserva(titular, pista, tarifa, fecha, "15:00", "16:00");

        String html = mockMvc.perform(get("/disponibilidad")
                        .param("fecha", fecha.toString())
                        .param("inicio", "15:00")
                        .param("fin", "16:00")
                        .session(sesionComo("cliente@boloadmin.test", "cliente123")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain(reserva.getCodigo()).doesNotContain(titular.getNombre());
    }

    @Test
    @DisplayName("AUDIT-07 | El favicon SVG es público")
    void faviconSvgEsPublico() throws Exception {
        mockMvc.perform(get("/favicon.svg")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("AUDIT-08 | Comprobante disponible solo para caja y administración")
    void comprobanteSoloParaCajaYAdministracion() throws Exception {
        Reserva reserva = crearReservaDePrueba("AUD08");
        Pago pago = registrarPago(reserva, "12000.00", MedioPago.EFECTIVO);
        String url = "/pagos/" + pago.getId() + "/comprobante";

        mockMvc.perform(get(url).session(sesionComo("cajero@boloadmin.test", "caja123")))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/comprobante"))
                .andExpect(content().string(containsString(reserva.getCodigo())));
        mockMvc.perform(get(url).session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk());
        mockMvc.perform(get(url).session(sesionComo("gerente@boloadmin.test", "gerente123")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(url).session(sesionComo("recepcion@boloadmin.test", "recep123")))
                .andExpect(status().isForbidden());
    }

    private Reserva crearReservaDePrueba(String etiqueta) throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Cliente Sprint3 " + etiqueta + " " + sufijo,
                telefonoUnico(), "s3." + etiqueta + "." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-S3-" + etiqueta + "-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa S3 " + etiqueta + " " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(60 + Math.abs(sufijo.hashCode() % 120));
        return crearReserva(cliente, pista, tarifa, fecha, "10:00", "11:00");
    }

    private Pago registrarPago(Reserva reserva, String valor, MedioPago medio) throws Exception {
        MockHttpSession cajero = sesionComo("cajero@boloadmin.test", "caja123");
        mockMvc.perform(post("/pagos")
                        .with(csrf()).session(cajero)
                        .param("reservaId", String.valueOf(reserva.getId()))
                        .param("valor", valor)
                        .param("medioPago", medio.name()))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        return pagoRepository.findByReservaIdOrderByFechaPagoDesc(reserva.getId())
                .stream().findFirst().orElseThrow();
    }

    private Pago registrarPagoDirecto(Reserva reserva, String valor,
                                       LocalDateTime fecha, MedioPago medio) {
        Pago pago = new Pago();
        pago.setReserva(reserva);
        pago.setValor(new BigDecimal(valor));
        pago.setFechaPago(fecha);
        pago.setMedioPago(medio);
        pago.setEstado(PagoEstado.PAGADO);
        return pagoRepository.saveAndFlush(pago);
    }

    private Cliente crearCliente(String nombre, String telefono, String correo) {
        Cliente cliente = new Cliente();
        cliente.setNombre(nombre);
        cliente.setTelefono(telefono);
        cliente.setCorreo(correo);
        return clienteRepository.saveAndFlush(cliente);
    }

    private Pista crearPista(String codigo) {
        Pista pista = new Pista();
        pista.setCodigo(codigo);
        pista.setCapacidad(6);
        pista.setEstado(PistaEstado.DISPONIBLE);
        pista.setDescripcion("Pista de prueba Sprint 3");
        return pistaRepository.saveAndFlush(pista);
    }

    private Tarifa crearTarifa(String nombre) {
        Tarifa tarifa = new Tarifa();
        tarifa.setNombre(nombre);
        tarifa.setDuracionMinutos(60);
        tarifa.setPrecio(new BigDecimal("45000.00"));
        tarifa.setActiva(true);
        return tarifaRepository.saveAndFlush(tarifa);
    }

    private Reserva crearReserva(Cliente cliente, Pista pista, Tarifa tarifa,
                                 LocalDate fecha, String inicio, String fin) throws Exception {
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        mockMvc.perform(post("/recepcion/reservas")
                        .with(csrf()).session(recepcion)
                        .param("clienteId", String.valueOf(cliente.getId()))
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", inicio)
                        .param("horaFin", fin)
                        .param("jugadores", "2"))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        return reservaRepository.findByClienteIdOrderByFechaDescHoraInicioDesc(cliente.getId())
                .stream()
                .filter(reserva -> reserva.getEstado() == ReservaEstado.CONFIRMADA
                        && reserva.getFecha().equals(fecha)
                        && reserva.getHoraInicio().toString().equals(inicio))
                .findFirst()
                .orElseThrow();
    }

    private String telefonoUnico() {
        long valor = Math.abs(System.nanoTime() % 1_000_000_000L);
        return String.format("3%09d", valor);
    }

    private MockHttpSession sesionComo(String correo, String clave) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .session(sesion)
                        .param("username", correo)
                        .param("password", clave))
                .andExpect(status().is3xxRedirection());
        return sesion;
    }
}
