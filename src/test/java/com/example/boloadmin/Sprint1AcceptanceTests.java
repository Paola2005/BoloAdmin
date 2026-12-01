package com.example.boloadmin;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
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
 * Escenarios Given/When/Then del Sprint 1 ejecutados contra MySQL.
 * Cada prueba inicia sesiÃ³n con un usuario semilla para respetar el flujo real
 * de autenticaciÃ³n y autorizaciÃ³n.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Sprint1AcceptanceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PistaRepository pistaRepository;

    @Autowired
    private TarifaRepository tarifaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("SDD-01 | Given un administrador activo. When ingresa credenciales vÃ¡lidas. Then accede al panel.")
    void loginConCredencialesValidasMuestraPanel() throws Exception {
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(get("/dashboard").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attributeExists("totalPistas", "usuariosActivos", "tarifasActivas"));
    }

    @Test
    @DisplayName("SDD-01 | Given credenciales invÃ¡lidas. When se envÃ­an. Then vuelve al login con error.")
    void loginConCredencialesInvalidasMuestraError() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin@boloadmin.test")
                        .param("password", "clave-erronea"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("SDD-01 | Given un usuario inactivo. When intenta iniciar sesiÃ³n. Then se rechaza.")
    void usuarioInactivoNoPuedeIniciarSesion() throws Exception {
        var usuario = usuarioRepository.findByCorreo("cliente@boloadmin.test").orElseThrow();
        usuario.setActivo(false);
        usuarioRepository.saveAndFlush(usuario);
        entityManager.clear();

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "cliente@boloadmin.test")
                        .param("password", "cliente123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("SDD-17 | Given un recepcionista autenticado. When abre usuarios. Then se deniega el acceso.")
    void recepcionistaNoPuedeAccederAUsuarios() throws Exception {
        MockHttpSession sesion = sesionComo("recepcion@boloadmin.test", "recep123");

        mockMvc.perform(get("/usuarios").session(sesion))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SDD-17 | Given un administrador autenticado. When abre usuarios. Then ve el listado.")
    void administradorPuedeAccederAUsuarios() throws Exception {
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(get("/usuarios").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/list"))
                .andExpect(model().attributeExists("usuarios"));
    }

    @Test
    @DisplayName("SDD-02/SDD-19 | Given datos vÃ¡lidos. When se guarda una pista. Then aparece en la BD.")
    void crearPistaValidaLaPersiste() throws Exception {
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/pistas")
                        .with(csrf())
                        .session(sesion)
                        .param("codigo", "p-test-01")
                        .param("capacidad", "4")
                        .param("estado", "DISPONIBLE")
                        .param("descripcion", "Pista de prueba SDD-02"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pistas"));

        assertThat(pistaRepository.findByCodigo("P-TEST-01")).isPresent();
        assertThat(pistaRepository.findByCodigo("P-TEST-01").orElseThrow().getCapacidad()).isEqualTo(4);
    }

    @Test
    @DisplayName("SDD-02 | Given un cÃ³digo existente. When se repite. Then se rechaza sin duplicar.")
    void codigoDuplicadoDePistaEsRechazado() throws Exception {
        long cantidadInicial = pistaRepository.count();
        Pista existente = new Pista();
        existente.setCodigo("P-DUP-01");
        existente.setCapacidad(4);
        existente.setEstado(PistaEstado.DISPONIBLE);
        pistaRepository.saveAndFlush(existente);

        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/pistas")
                        .with(csrf())
                        .session(sesion)
                        .param("codigo", "P-DUP-01")
                        .param("capacidad", "6")
                        .param("estado", "DISPONIBLE"))
                .andExpect(status().isOk())
                .andExpect(view().name("pistas/form"))
                .andExpect(model().attributeHasFieldErrors("pista", "codigo"));

        assertThat(pistaRepository.findByCodigo("P-DUP-01")).isPresent();
        assertThat(pistaRepository.count()).isEqualTo(cantidadInicial + 1);
    }

    @Test
    @DisplayName("SDD-18 | Given un formulario incompleto. When se envÃ­a. Then no se guarda y se seÃ±alan errores.")
    void formularioIncompletoDePistaNoGuarda() throws Exception {
        long cantidadInicial = pistaRepository.count();
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/pistas")
                        .with(csrf())
                        .session(sesion)
                        .param("codigo", "")
                        .param("capacidad", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("pistas/form"))
                .andExpect(model().attributeHasFieldErrors("pista", "codigo"))
                .andExpect(model().attributeHasFieldErrors("pista", "capacidad"));

        assertThat(pistaRepository.count()).isEqualTo(cantidadInicial);
    }

    @Test
    @DisplayName("SDD-19 | Given una pista guardada. When se limpia el persistence context. Then se recupera de MySQL.")
    void persistenciaSeConsultaDesdeBaseDeDatos() {
        Pista pista = new Pista();
        pista.setCodigo("P-PERS-01");
        pista.setCapacidad(5);
        pista.setEstado(PistaEstado.DISPONIBLE);
        pistaRepository.saveAndFlush(pista);
        entityManager.clear();

        Pista recuperada = pistaRepository.findByCodigo("P-PERS-01").orElseThrow();
        assertThat(recuperada.getId()).isNotNull();
        assertThat(recuperada.getEstado()).isEqualTo(PistaEstado.DISPONIBLE);
    }

    @Test
    @DisplayName("SDD-21 | Given una pista. When el tÃ©cnico cambia su estado. Then el cambio queda guardado.")
    void tecnicoPuedeCambiarEstadoDePista() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        MockHttpSession sesion = sesionComo("tecnico@boloadmin.test", "tecn123");

        mockMvc.perform(post("/pistas/{id}/estado", pista.getId())
                        .with(csrf())
                        .session(sesion)
                        .param("estado", "MANTENIMIENTO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pistas"));

        entityManager.flush();
        entityManager.clear();
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.MANTENIMIENTO);
    }

    @Test
    @DisplayName("SDD-04 | Given una tarifa vÃ¡lida. When se crea. Then queda disponible para selecciÃ³n.")
    void crearTarifaValidaQuedaActiva() throws Exception {
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/tarifas")
                        .with(csrf())
                        .session(sesion)
                        .param("nombre", "Tarifa SDD-04")
                        .param("duracionMinutos", "45")
                        .param("precio", "30000.00")
                        .param("activa", "on"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tarifas"));

        assertThat(tarifaRepository.findByActivaTrueOrderByNombreAsc())
                .extracting(Tarifa::getNombre)
                .contains("Tarifa SDD-04");
    }

    @Test
    @DisplayName("SDD-18 | Given una tarifa con precio cero. When se envÃ­a. Then se rechaza.")
    void tarifaConPrecioCeroEsRechazada() throws Exception {
        long cantidadInicial = tarifaRepository.count();
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(post("/tarifas")
                        .with(csrf())
                        .session(sesion)
                        .param("nombre", "Tarifa invÃ¡lida")
                        .param("duracionMinutos", "30")
                        .param("precio", "0"))
                .andExpect(status().isOk())
                .andExpect(view().name("tarifas/form"))
                .andExpect(model().attributeHasFieldErrors("tarifa", "precio"));

        assertThat(tarifaRepository.count()).isEqualTo(cantidadInicial);
    }

    @Test
    @DisplayName("SDD-20 | Given una cadena con caracteres SQL. When se usa como filtro. Then se trata como dato.")
    void busquedaConCaracteresEspecialesEsSegura() throws Exception {
        MockHttpSession sesion = sesionComo("admin@boloadmin.test", "admin123");

        mockMvc.perform(get("/pistas")
                        .session(sesion)
                        .param("q", "' OR 1=1 --"))
                .andExpect(status().isOk())
                .andExpect(view().name("pistas/list"))
                .andExpect(model().attributeExists("pistas"))
                .andExpect(model().attribute("q", "' OR 1=1 --"));
    }

    @Test
    @DisplayName("SDD-17 | Given un cliente autenticado. When intenta abrir módulos internos. Then se deniega el acceso.")
    void clienteAccedeSoloASusConsultasPermitidas() throws Exception {
        MockHttpSession sesion = sesionComo("cliente@boloadmin.test", "cliente123");

        mockMvc.perform(get("/pistas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("pistas/disponibilidad"))
                .andExpect(model().attributeExists("pistas"));

        mockMvc.perform(get("/tarifas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("tarifas/disponibles"))
                .andExpect(model().attributeExists("tarifas"));

        mockMvc.perform(get("/dashboard").session(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Portal de")))
                .andExpect(content().string(not(containsString("Usuarios activos"))));

        mockMvc.perform(get("/usuarios").session(sesion))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/pistas/nueva").session(sesion))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/tarifas/nueva").session(sesion))
                .andExpect(status().isForbidden());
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
