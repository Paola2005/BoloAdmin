package com.example.boloadmin;

import com.example.boloadmin.domain.Cliente;
import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Reserva;
import com.example.boloadmin.domain.ReservaEstado;
import com.example.boloadmin.domain.Rol;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.ClienteRepository;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.ReservaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Verificación real de la Landing pública y del módulo de reservas sobre MySQL.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LandingYReservasTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PistaRepository pistaRepository;

    @Autowired
    private TarifaRepository tarifaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("LAND-01 | La Landing es pública, usa JPA y no expone el dashboard.")
    void landingPublicaMuestraDatosRealesYSinPanel() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("landing/index"))
                .andExpect(model().attributeExists("pistas", "tarifas", "contacto"))
                .andReturn();

        String html = resultado.getResponse().getContentAsString();
        assertThat(html)
                .contains("VIVE LA EXPERIENCIA DEL BOWLING")
                .contains("Disfruta, compite y comparte momentos inolvidables")
                .contains("VIVE LA EXPERIENCIA")
                .contains("P-01")
                .contains("60 minutos")
                .contains("Por configurar")
                .contains("href=\"/reservas\"")
                .contains("href=\"/registro\"")
                .doesNotContain("app-shell")
                .doesNotContain("id=\"appSidebar\"");

        @SuppressWarnings("unchecked")
        List<Pista> pistas = (List<Pista>) resultado.getModelAndView().getModel().get("pistas");
        assertThat(pistas).isNotEmpty().allMatch(p -> p.getEstado() == PistaEstado.DISPONIBLE);
        assertThat(pistas).extracting(Pista::getCodigo).contains("P-01").doesNotContain("P-03");

        @SuppressWarnings("unchecked")
        List<Tarifa> tarifas = (List<Tarifa>) resultado.getModelAndView().getModel().get("tarifas");
        assertThat(tarifas).isNotEmpty().allMatch(Tarifa::isActiva);
        assertThat(tarifas).extracting(Tarifa::getNombre)
                .contains("60 minutos")
                .doesNotContain("Tarifa nocturna (inactiva)");
    }

    @Test
    @DisplayName("LAND-02 | Pistas y tarifas nuevas aparecen sin recargar datos ficticios.")
    void landingReflejaCambiosDeMySQL() throws Exception {
        MockHttpSession admin = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/pistas")
                        .with(csrf())
                        .session(admin)
                        .param("codigo", "P-LAND-QA")
                        .param("capacidad", "5")
                        .param("estado", "DISPONIBLE")
                        .param("descripcion", "Pista creada en prueba de Landing"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/tarifas")
                        .with(csrf())
                        .session(admin)
                        .param("nombre", "Tarifa Land QA")
                        .param("duracionMinutos", "45")
                        .param("precio", "30000.00")
                        .param("activa", "on"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("P-LAND-QA")))
                .andExpect(content().string(containsString("Tarifa Land QA")));
    }

    @Test
    @DisplayName("LAND-03 | Las páginas legales existen y no son enlaces muertos.")
    void paginasLegalesSonPublicas() throws Exception {
        mockMvc.perform(get("/privacidad"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Política de privacidad")));
        mockMvc.perform(get("/terminos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Términos y condiciones")));
    }

    @Test
    @DisplayName("REG-00 | GET /registro y el render de errores no vuelven a dar 500.")
    void registroRenderizaFormularioYErroresDeCampo() throws Exception {
        String formulario = mockMvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(formulario)
                .contains("Crear cuenta")
                .contains("name=\"correo\"")
                .contains("action=\"/registro\"");

        String conErrores = mockMvc.perform(post("/registro")
                        .with(csrf())
                        .param("nombre", "")
                        .param("correo", "correo-invalido")
                        .param("clave", "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors(
                        "registroForm", "nombre", "correo", "clave"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(conErrores)
                .contains("Revisa los campos marcados")
                .contains("El correo debe tener un formato válido");
    }

    @Test
    @DisplayName("REG-01 | El registro público crea un CLIENTE con clave BCrypt y permite entrar.")
    void registroPublicoCreaClienteConHash() throws Exception {
        String correo = "registro." + UUID.randomUUID().toString().substring(0, 8) + "@boloadmin.test";

        mockMvc.perform(post("/registro")
                        .with(csrf())
                        .param("nombre", "Cliente Registrado")
                        .param("correo", correo)
                        .param("clave", "clave123")
                        .param("telefono", "3001112233"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registro"));

        Usuario usuario = usuarioRepository.findByCorreo(correo).orElseThrow();
        assertThat(usuario.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(usuario.isActivo()).isTrue();
        assertThat(usuario.getClaveHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("clave123", usuario.getClaveHash())).isTrue();

        Cliente cliente = clienteRepository.findAll().stream()
                .filter(c -> correo.equals(c.getCorreo()))
                .findFirst()
                .orElseThrow();
        assertThat(cliente.getUsuario().getId()).isEqualTo(usuario.getId());

        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .session(sesion)
                        .param("username", correo)
                        .param("password", "clave123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    @DisplayName("RES-01 | RESERVAR AHORA sin sesión lleva al login y vuelve a reservas tras entrar.")
    void reservarSinSesionConservaLaSolicitud() throws Exception {
        mockMvc.perform(get("/reservas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(result -> assertThat(result.getResponse().getRedirectedUrl()).contains("/login"));

        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(get("/reservas").session(sesion))
                .andExpect(status().is3xxRedirection());

        MvcResult login = mockMvc.perform(post("/login")
                        .with(csrf())
                        .session(sesion)
                        .param("username", "cliente@boloadmin.test")
                        .param("password", "cliente123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String destino = login.getResponse().getRedirectedUrl();
        assertThat(destino).isNotNull().contains("/reservas").doesNotContain("/dashboard");

        mockMvc.perform(get("/reservas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/form"))
                .andExpect(content().string(containsString("Reserva tu pista")));
    }

    @Test
    @DisplayName("RES-02 | Un cliente reserva y el mismo bloque no puede reservarse dos veces.")
    void clienteReservaYBloqueOcupadoEsRechazado() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = tarifaActiva(60);
        LocalDate fecha = LocalDate.now().plusDays(21);
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");
        long inicial = reservaRepository.count();

        mockMvc.perform(post("/reservas")
                        .with(csrf())
                        .session(cliente)
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "18:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));

        entityManager.flush();
        entityManager.clear();
        assertThat(reservaRepository.count()).isEqualTo(inicial + 1);
        Reserva guardada = reservaRepository.findAll().stream()
                .filter(r -> r.getEstado() == ReservaEstado.CONFIRMADA)
                .reduce((first, second) -> second)
                .orElseThrow();
        assertThat(guardada.getHoraFin().toString()).isEqualTo("19:00");
        assertThat(guardada.getSlotKey()).isNotBlank();

        mockMvc.perform(post("/reservas")
                        .with(csrf())
                        .session(cliente)
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "18:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/form"))
                .andExpect(model().attributeHasFieldErrors("reservaForm", "horaInicio"))
                .andExpect(content().string(containsString("Ese bloque ya est")));

        entityManager.flush();
        entityManager.clear();
        assertThat(reservaRepository.count()).isEqualTo(inicial + 1);
    }

    @Test
    @DisplayName("RES-03 | La reserva aparece en recepción y el cliente no ve ese panel.")
    void reservaApareceEnPanelDeRecepcion() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = tarifaActiva(60);
        LocalDate fecha = LocalDate.now().plusDays(22);
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");

        crearReserva(cliente, pista, tarifa, fecha, "16:00");
        entityManager.flush();
        entityManager.clear();

        String htmlRecepcion = mockMvc.perform(get("/recepcion/reservas")
                        .session(sesionComo("recepcion@boloadmin.test", "recep123")))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/recepcion"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(htmlRecepcion)
                .contains(pista.getCodigo())
                .contains("cliente@boloadmin.test")
                .contains(fecha.toString());

        mockMvc.perform(get("/recepcion/reservas").session(cliente))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/recepcion/reservas")
                        .session(sesionComo("admin@boloadmin.test", "admin123")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("RES-04 | Un cliente no puede cancelar la reserva de otro cliente.")
    void clienteNoCancelaReservaAjena() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = tarifaActiva(60);
        LocalDate fecha = LocalDate.now().plusDays(23);
        MockHttpSession dueno = sesionComo("cliente@boloadmin.test", "cliente123");

        crearReserva(dueno, pista, tarifa, fecha, "14:00");
        entityManager.flush();
        entityManager.clear();
        Reserva reserva = reservaRepository.findAll().stream()
                .filter(r -> r.getEstado() == ReservaEstado.CONFIRMADA)
                .reduce((first, second) -> second)
                .orElseThrow();

        String correoOtro = "otro." + UUID.randomUUID().toString().substring(0, 8) + "@boloadmin.test";
        Usuario otro = new Usuario();
        otro.setNombre("Otro Cliente");
        otro.setCorreo(correoOtro);
        otro.setClaveHash(passwordEncoder.encode("clave123"));
        otro.setRol(Rol.CLIENTE);
        otro.setActivo(true);
        usuarioRepository.saveAndFlush(otro);

        MockHttpSession sesionOtro = new MockHttpSession();
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .session(sesionOtro)
                        .param("username", correoOtro)
                        .param("password", "clave123"))
                .andExpect(redirectedUrl("/dashboard"));

        mockMvc.perform(post("/reservas/" + reserva.getId() + "/cancelar")
                        .with(csrf())
                        .session(sesionOtro))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));

        entityManager.flush();
        entityManager.clear();
        assertThat(reservaRepository.findById(reserva.getId()).orElseThrow().getEstado())
                .isEqualTo(ReservaEstado.CONFIRMADA);
    }

    @Test
    @DisplayName("RES-05 | Cancelar libera el bloque y permite reservarlo otra vez.")
    void cancelacionLiberaElBloque() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = tarifaActiva(60);
        LocalDate fecha = LocalDate.now().plusDays(24);
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");

        crearReserva(cliente, pista, tarifa, fecha, "12:00");
        entityManager.flush();
        entityManager.clear();
        Reserva original = reservaRepository.findAll().stream()
                .filter(r -> r.getEstado() == ReservaEstado.CONFIRMADA)
                .reduce((first, second) -> second)
                .orElseThrow();

        mockMvc.perform(post("/reservas/" + original.getId() + "/cancelar")
                        .with(csrf())
                        .session(cliente))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));

        entityManager.flush();
        entityManager.clear();
        Reserva cancelada = reservaRepository.findById(original.getId()).orElseThrow();
        assertThat(cancelada.getEstado()).isEqualTo(ReservaEstado.CANCELADA);
        assertThat(cancelada.getSlotKey()).isNull();

        crearReserva(cliente, pista, tarifa, fecha, "12:00");
        entityManager.flush();
        entityManager.clear();
        assertThat(reservaRepository.countByEstado(ReservaEstado.CONFIRMADA)).isEqualTo(1);
        assertThat(reservaRepository.countByEstado(ReservaEstado.CANCELADA)).isEqualTo(1);
    }

    @Test
    @DisplayName("RES-06 | Pistas no disponibles y tarifas inactivas no pueden reservarse.")
    void noSeReservaConPistaInactivaNiTarifaInactiva() throws Exception {
        Pista mantenimiento = pistaRepository.findByCodigo("P-03").orElseThrow();
        Pista disponible = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa activa = tarifaActiva(60);
        Tarifa inactiva = tarifaRepository.findByNombreContainingIgnoreCase("Tarifa nocturna")
                .stream().findFirst().orElseThrow();
        LocalDate fecha = LocalDate.now().plusDays(25);
        MockHttpSession cliente = sesionComo("cliente@boloadmin.test", "cliente123");

        mockMvc.perform(post("/reservas")
                        .with(csrf())
                        .session(cliente)
                        .param("pistaId", String.valueOf(mantenimiento.getId()))
                        .param("tarifaId", String.valueOf(activa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/form"))
                .andExpect(model().attributeHasFieldErrors("reservaForm", "pistaId"));

        mockMvc.perform(post("/reservas")
                        .with(csrf())
                        .session(cliente)
                        .param("pistaId", String.valueOf(disponible.getId()))
                        .param("tarifaId", String.valueOf(inactiva.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/form"))
                .andExpect(model().attributeHasFieldErrors("reservaForm", "tarifaId"));

        assertThat(reservaRepository.count()).isZero();
    }

    private Tarifa tarifaActiva(int duracion) {
        return tarifaRepository.findByActivaTrueOrderByNombreAsc().stream()
                .filter(tarifa -> tarifa.getDuracionMinutos() == duracion)
                .findFirst()
                .orElseThrow();
    }

    private void crearReserva(MockHttpSession sesion, Pista pista, Tarifa tarifa,
                              LocalDate fecha, String horaInicio) throws Exception {
        mockMvc.perform(post("/reservas")
                        .with(csrf())
                        .session(sesion)
                        .param("pistaId", String.valueOf(pista.getId()))
                        .param("tarifaId", String.valueOf(tarifa.getId()))
                        .param("fecha", fecha.toString())
                        .param("horaInicio", horaInicio))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));
    }

    private MockHttpSession sesionComo(String correo, String clave) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .session(sesion)
                        .param("username", correo)
                        .param("password", clave))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
        return sesion;
    }
}
