package com.example.boloadmin;

import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.domain.TurnoEstado;
import com.example.boloadmin.domain.TurnoJuego;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.TurnoJuegoRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Sprint 2: 13 pruebas obligatorias sobre clientes, reservas, disponibilidad
 * y turnos. Todas se ejecutan contra la base real de pruebas de MySQL.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Sprint2Tests {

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
    private TurnoJuegoRepository turnoJuegoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("SPRINT2-01 | Cliente válido se registra y aparece en el listado")
    void clienteValidoSeRegistraYApareceEnElListado() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String correo = "s2.cliente." + sufijo + "@boloadmin.test";
        String nombre = "Cliente Sprint2 " + sufijo;

        mockMvc.perform(post("/clientes")
                        .with(csrf())
                        .session(sesionComo("recepcion@boloadmin.test", "recep123"))
                        .param("nombre", nombre)
                        .param("telefono", "3001112233")
                        .param("correo", correo))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();

        Cliente guardado = clienteRepository.findByCorreoIgnoreCase(correo).orElseThrow();
        assertThat(guardado.getNombre()).isEqualTo(nombre);
        assertThat(guardado.getTelefono()).isEqualTo("3001112233");

        String html = mockMvc.perform(get("/clientes")
                        .param("q", sufijo)
                        .session(sesionComo("recepcion@boloadmin.test", "recep123")))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/list"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains(nombre).contains("3001112233");
    }

    @Test
    @DisplayName("SPRINT2-02 | Cliente duplicado por correo o por nombre y teléfono es rechazado")
    void clienteDuplicadoEsRechazado() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String correo = "s2.dup." + sufijo + "@boloadmin.test";
        crearCliente("Duplicado Original " + sufijo, "3221110000", correo);
        crearCliente("Sin Correo " + sufijo, "3222220000", null);

        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        long totalAntes = clienteRepository.count();

        mockMvc.perform(post("/clientes")
                        .with(csrf()).session(recepcion)
                        .param("nombre", "Otro Nombre " + sufijo)
                        .param("telefono", "3334445555")
                        .param("correo", correo.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/form"))
                .andExpect(model().attributeHasFieldErrors("clienteForm", "correo"));

        mockMvc.perform(post("/clientes")
                        .with(csrf()).session(recepcion)
                        .param("nombre", "sin correo " + sufijo)
                        .param("telefono", "3222220000")
                        .param("correo", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/form"))
                .andExpect(model().attributeHasFieldErrors("clienteForm", "telefono"));

        entityManager.flush();
        entityManager.clear();
        assertThat(clienteRepository.count()).isEqualTo(totalAntes);
    }

    @Test
    @DisplayName("SPRINT2-03 | Cliente con campos obligatorios vacíos no se guarda")
    void clienteConCamposVaciosNoSeGuarda() throws Exception {
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        long totalAntes = clienteRepository.count();

        mockMvc.perform(post("/clientes")
                        .with(csrf()).session(recepcion)
                        .param("nombre", "   ")
                        .param("telefono", "")
                        .param("correo", "correo-invalido"))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/form"))
                .andExpect(model().attributeHasFieldErrors(
                        "clienteForm", "nombre", "telefono", "correo"))
                .andExpect(content().string(containsString("Revisa los campos marcados")));

        entityManager.flush();
        entityManager.clear();
        assertThat(clienteRepository.count()).isEqualTo(totalAntes);
    }

    @Test
    @DisplayName("SPRINT2-04 | Reserva válida genera código único y queda CONFIRMADA")
    void reservaValidaGeneraCodigoUnico() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Codigo " + sufijo, "3110000001",
                "s2.codigo." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-S2-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa S2 " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(31);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        Reserva primera = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "10:00", "11:00", 3);
        Reserva segunda = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "11:00", "12:00", 3);

        assertThat(primera.getCodigo()).matches("RES-[0-9A-F]{10}");
        assertThat(segunda.getCodigo()).matches("RES-[0-9A-F]{10}").isNotEqualTo(primera.getCodigo());
        assertThat(primera.getEstado()).isEqualTo(ReservaEstado.CONFIRMADA);
        assertThat(primera.getCliente().getId()).isEqualTo(cliente.getId());
        assertThat(primera.getJugadores()).isEqualTo(3);
        assertThat(primera.getSlotKey()).isNotBlank();
        assertThat(reservaRepository.existsByCodigo(primera.getCodigo())).isTrue();

        String listado = mockMvc.perform(get("/recepcion/reservas").session(recepcion))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(listado).contains(primera.getCodigo()).contains(segunda.getCodigo());
    }

    @Test
    @DisplayName("SPRINT2-05 | Cruce 15:30-16:30 frente a 15:00-16:00 se rechaza al crear")
    void reservaSolapada15_30EsRechazada() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Cruce " + sufijo, "3110000002",
                "s2.cruce." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-CR-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Cruce " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(32);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        crearReservaAdmin(recepcion, cliente, pista, tarifa, fecha, "15:00", "16:00", 2);

        mockMvc.perform(post("/recepcion/reservas")
                        .with(csrf()).session(recepcion)
                        .param("clienteId", String.valueOf(cliente.getId()))
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "15:30")
                        .param("horaFin", "16:30")
                        .param("jugadores", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/admin-form"))
                .andExpect(model().attributeHasFieldErrors("reservaAdminForm", "horaInicio"))
                .andExpect(content().string(containsString("no está disponible")));

        entityManager.flush();
        entityManager.clear();
        assertThat(reservaRepository.findByClienteIdOrderByFechaDescHoraInicioDesc(cliente.getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("SPRINT2-06 | Reserva consecutiva 16:00-17:00 frente a 15:00-16:00 se acepta")
    void reservaConsecutiva16EsAceptada() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Consecutiva " + sufijo, "3110000003",
                "s2.consec." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-CO-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Consecutiva " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(33);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        Reserva primera = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "15:00", "16:00", 2);
        Reserva segunda = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "16:00", "17:00", 2);

        assertThat(primera.getHoraFin()).isEqualTo(segunda.getHoraInicio());
        assertThat(primera.getEstado()).isEqualTo(ReservaEstado.CONFIRMADA);
        assertThat(segunda.getEstado()).isEqualTo(ReservaEstado.CONFIRMADA);
        assertThat(reservaRepository.findByClienteIdOrderByFechaDescHoraInicioDesc(cliente.getId()))
                .hasSize(2);
    }

    @Test
    @DisplayName("SPRINT2-07 | El cruce también se valida al modificar una reserva vigente")
    void modificacionValidaCrucesYFranjaLibreSeGuarda() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Edicion " + sufijo, "3110000004",
                "s2.edicion." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-ED-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Edicion " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(34);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        Reserva editada = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "17:00", "18:00", 2);
        crearReservaAdmin(recepcion, cliente, pista, tarifa, fecha, "19:00", "20:00", 2);

        mockMvc.perform(post("/recepcion/reservas/" + editada.getId())
                        .with(csrf()).session(recepcion)
                        .param("clienteId", String.valueOf(cliente.getId()))
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "19:30")
                        .param("horaFin", "20:30")
                        .param("jugadores", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/admin-form"))
                .andExpect(model().attributeHasFieldErrors("reservaAdminForm", "horaInicio"));

        entityManager.flush();
        entityManager.clear();
        Reserva sinCambiar = reservaRepository.findById(editada.getId()).orElseThrow();
        assertThat(sinCambiar.getHoraInicio().toString()).isEqualTo("17:00");
        assertThat(sinCambiar.getHoraFin().toString()).isEqualTo("18:00");

        mockMvc.perform(post("/recepcion/reservas/" + editada.getId())
                        .with(csrf()).session(recepcion)
                        .param("clienteId", String.valueOf(cliente.getId()))
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "18:00")
                        .param("horaFin", "19:00")
                        .param("jugadores", "4"))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        Reserva modificada = reservaRepository.findById(editada.getId()).orElseThrow();
        assertThat(modificada.getHoraInicio().toString()).isEqualTo("18:00");
        assertThat(modificada.getHoraFin().toString()).isEqualTo("19:00");
        assertThat(modificada.getJugadores()).isEqualTo(4);
        assertThat(modificada.getSlotKey()).endsWith("|18:00");
    }

    @Test
    @DisplayName("SPRINT2-08 | Disponibilidad distingue libre, ocupada y fuera de servicio")
    void disponibilidadDistinguePistasOcupadasYFuerDeServicio() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Disponibilidad " + sufijo, "3110000005",
                "s2.disp." + sufijo + "@boloadmin.test");
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = crearTarifa("Tarifa Disponibilidad " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(35);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        crearReservaAdmin(recepcion, cliente, pista, tarifa, fecha, "15:00", "16:00", 2);

        MvcResult resultado = mockMvc.perform(get("/disponibilidad")
                        .param("fecha", fecha.toString())
                        .param("inicio", "15:00")
                        .param("fin", "16:00")
                        .session(recepcion))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/disponibilidad"))
                .andExpect(model().attributeExists("filas", "fecha", "inicio", "fin"))
                .andReturn();

        String html = resultado.getResponse().getContentAsString();
        assertThat(html)
                .contains("P-01").contains("Ocupada")
                .contains("P-02").contains("Libre")
                .contains("P-03").contains("Mantenimiento")
                .contains("P-04").contains("Fuera de servicio");
    }

    @Test
    @DisplayName("SPRINT2-09 | Cancelar reserva cambia el estado y libera la franja")
    void cancelarReservaLiberaLaFranja() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Cancelacion " + sufijo, "3110000006",
                "s2.cancela." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-CA-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Cancelacion " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(36);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        Reserva reserva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "10:00", "11:00", 2);

        mockMvc.perform(post("/recepcion/reservas/" + reserva.getId() + "/cancelar")
                        .with(csrf()).session(recepcion))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        Reserva cancelada = reservaRepository.findById(reserva.getId()).orElseThrow();
        assertThat(cancelada.getEstado()).isEqualTo(ReservaEstado.CANCELADA);
        assertThat(cancelada.getSlotKey()).isNull();

        Reserva nueva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "10:00", "11:00", 2);
        assertThat(nueva.getEstado()).isEqualTo(ReservaEstado.CONFIRMADA);
        assertThat(nueva.getCodigo()).isNotEqualTo(cancelada.getCodigo());
    }

    @Test
    @DisplayName("SPRINT2-10 | No se puede iniciar turno desde una reserva cancelada")
    void reservaCanceladaNoPuedeIniciarTurno() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Turno Cancelado " + sufijo, "3110000007",
                "s2.turnocanc." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-TC-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Turno Cancelado " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(37);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        MockHttpSession coordinador = sesionComo("coordinador@boloadmin.test", "coord123");

        Reserva reserva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "12:00", "13:00", 2);
        mockMvc.perform(post("/recepcion/reservas/" + reserva.getId() + "/cancelar")
                        .with(csrf()).session(recepcion))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/turnos/iniciar/" + reserva.getId())
                        .with(csrf()).session(coordinador))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        assertThat(turnoJuegoRepository.findByReservaId(reserva.getId())).isEmpty();
        assertThat(reservaRepository.findById(reserva.getId()).orElseThrow().getEstado())
                .isEqualTo(ReservaEstado.CANCELADA);
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.DISPONIBLE);
    }

    @Test
    @DisplayName("SPRINT2-11 | Iniciar turno registra hora real, EN_CURSO y pista ocupada")
    void iniciarTurnoRegistraHoraRealYEstado() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Inicio " + sufijo, "3110000008",
                "s2.inicio." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-IN-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Inicio " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(38);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        MockHttpSession coordinador = sesionComo("coordinador@boloadmin.test", "coord123");

        Reserva reserva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "14:00", "15:00", 2);
        LocalDateTime antes = LocalDateTime.now().minusSeconds(5);

        mockMvc.perform(post("/turnos/iniciar/" + reserva.getId())
                        .with(csrf()).session(coordinador))
                .andExpect(status().is3xxRedirection());

        LocalDateTime despues = LocalDateTime.now().plusSeconds(5);
        entityManager.flush();
        entityManager.clear();

        TurnoJuego turno = turnoJuegoRepository.findByReservaId(reserva.getId()).orElseThrow();
        assertThat(turno.getEstado()).isEqualTo(TurnoEstado.EN_CURSO);
        assertThat(turno.getHoraInicioReal()).isBetween(antes, despues);
        assertThat(turno.getHoraFinReal()).isNull();
        assertThat(reservaRepository.findById(reserva.getId()).orElseThrow().getEstado())
                .isEqualTo(ReservaEstado.EN_CURSO);
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.OCUPADA);

        String htmlTurnos = mockMvc.perform(get("/turnos").session(coordinador))
                .andExpect(status().isOk())
                .andExpect(view().name("turnos/list"))
                .andReturn().getResponse().getContentAsString();
        assertThat(htmlTurnos).contains(reserva.getCodigo()).contains("En curso");
    }

    @Test
    @DisplayName("SPRINT2-12 | Finalizar turno registra hora real, FINALIZADO y libera pista")
    void finalizarTurnoRegistraHoraRealYLiberaPista() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        Cliente cliente = crearCliente("Titular Fin " + sufijo, "3110000009",
                "s2.fin." + sufijo + "@boloadmin.test");
        Pista pista = crearPista("P-FI-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Fin " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(39);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");
        MockHttpSession coordinador = sesionComo("coordinador@boloadmin.test", "coord123");

        Reserva reserva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "16:00", "17:00", 2);
        mockMvc.perform(post("/turnos/iniciar/" + reserva.getId())
                        .with(csrf()).session(coordinador))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();
        TurnoJuego enCurso = turnoJuegoRepository.findByReservaId(reserva.getId()).orElseThrow();
        LocalDateTime antes = LocalDateTime.now().minusSeconds(5);

        mockMvc.perform(post("/turnos/" + enCurso.getId() + "/finalizar")
                        .with(csrf()).session(coordinador))
                .andExpect(status().is3xxRedirection());

        LocalDateTime despues = LocalDateTime.now().plusSeconds(5);
        entityManager.flush();
        entityManager.clear();

        TurnoJuego finalizado = turnoJuegoRepository.findById(enCurso.getId()).orElseThrow();
        assertThat(finalizado.getEstado()).isEqualTo(TurnoEstado.FINALIZADO);
        assertThat(finalizado.getHoraFinReal()).isBetween(antes, despues);
        assertThat(finalizado.getHoraFinReal()).isAfterOrEqualTo(finalizado.getHoraInicioReal());

        Reserva reservaFinal = reservaRepository.findById(reserva.getId()).orElseThrow();
        assertThat(reservaFinal.getEstado()).isEqualTo(ReservaEstado.FINALIZADA);
        assertThat(reservaFinal.getSlotKey()).isNull();
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.DISPONIBLE);
    }

    @Test
    @DisplayName("SPRINT2-13 | Persistencia real y RBAC de los módulos del Sprint 2")
    void persistenciaRealYAccesoPorRol() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String correo = "s2.persist." + sufijo + "@boloadmin.test";
        Cliente cliente = crearCliente("Titular Persistencia " + sufijo, "3110000010", correo);
        Pista pista = crearPista("P-PE-" + sufijo);
        Tarifa tarifa = crearTarifa("Tarifa Persistencia " + sufijo);
        LocalDate fecha = LocalDate.now().plusDays(40);
        MockHttpSession recepcion = sesionComo("recepcion@boloadmin.test", "recep123");

        Reserva reserva = crearReservaAdmin(recepcion, cliente, pista, tarifa,
                fecha, "09:00", "10:00", 2);
        entityManager.flush();
        entityManager.clear();

        assertThat(clienteRepository.findByCorreoIgnoreCase(correo)).isPresent();
        List<Reserva> recargadas = reservaRepository.findAll();
        assertThat(recargadas).extracting(Reserva::getCodigo).contains(reserva.getCodigo());

        mockMvc.perform(get("/clientes").session(sesionComo("cliente@boloadmin.test", "cliente123")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/clientes").session(recepcion))
                .andExpect(status().isOk());
        mockMvc.perform(get("/turnos").session(recepcion))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/turnos").session(sesionComo("coordinador@boloadmin.test", "coord123")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/disponibilidad")
                        .session(sesionComo("cliente@boloadmin.test", "cliente123")))
                .andExpect(status().isOk());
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
        pista.setDescripcion("Pista de prueba Sprint 2");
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

    private Reserva crearReservaAdmin(MockHttpSession sesion, Cliente cliente, Pista pista,
                                      Tarifa tarifa, LocalDate fecha, String inicio,
                                      String fin, int jugadores) throws Exception {
        mockMvc.perform(post("/recepcion/reservas")
                        .with(csrf()).session(sesion)
                        .param("clienteId", String.valueOf(cliente.getId()))
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", inicio)
                        .param("horaFin", fin)
                        .param("jugadores", String.valueOf(jugadores)))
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

