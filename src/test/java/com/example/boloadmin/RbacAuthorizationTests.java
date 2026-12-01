package com.example.boloadmin;

import com.example.boloadmin.domain.Pista;
import com.example.boloadmin.domain.PistaEstado;
import com.example.boloadmin.domain.Tarifa;
import com.example.boloadmin.domain.Usuario;
import com.example.boloadmin.repository.PistaRepository;
import com.example.boloadmin.repository.TarifaRepository;
import com.example.boloadmin.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Verificación real del control de acceso basado en roles:
 * paneles diferenciados, URLs directas, operaciones de escritura y aislamiento del cliente.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RbacAuthorizationTests {

    private static final Map<String, String[]> CREDENCIALES = Map.of(
            "ADMIN_GENERAL", new String[]{"admin@boloadmin.test", "admin123"},
            "RECEPCIONISTA", new String[]{"recepcion@boloadmin.test", "recep123"},
            "CAJERO", new String[]{"cajero@boloadmin.test", "caja123"},
            "COORDINADOR_PISTAS", new String[]{"coordinador@boloadmin.test", "coord123"},
            "TECNICO_MANTENIMIENTO", new String[]{"tecnico@boloadmin.test", "tecn123"},
            "GERENTE", new String[]{"gerente@boloadmin.test", "gerente123"},
            "CLIENTE", new String[]{"cliente@boloadmin.test", "cliente123"}
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PistaRepository pistaRepository;

    @Autowired
    private TarifaRepository tarifaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("RBAC-01 | Los siete roles acceden a su propio panel sin error.")
    void todosLosRolesAccedenASuPanel() {
        CREDENCIALES.forEach((rol, credenciales) -> {
            try {
                MockHttpSession sesion = sesionComo(credenciales[0], credenciales[1]);
                mockMvc.perform(get("/dashboard").session(sesion))
                        .andExpect(status().isOk())
                        .andExpect(view().name("dashboard"))
                        .andExpect(model().attributeExists("rolVista"));
            } catch (Exception ex) {
                throw new AssertionError("El rol " + rol + " no pudo abrir su panel", ex);
            }
        });
    }

    @Test
    @DisplayName("RBAC-02 | Cada rol visualiza un panel distinto acorde a sus responsabilidades.")
    void panelDiferenciadoPorRol() throws Exception {
        Map<String, String> textosEsperados = Map.of(
                "ADMIN_GENERAL", "Control total de tu",
                "RECEPCIONISTA", "RECEPCIÓN // EN LÍNEA",
                "CAJERO", "CAJA // SOLO LECTURA",
                "COORDINADOR_PISTAS", "Panel de coordinación de pistas",
                "TECNICO_MANTENIMIENTO", "Panel técnico",
                "GERENTE", "SUPERVISIÓN // SOLO LECTURA",
                "CLIENTE", "Portal de"
        );

        textosEsperados.forEach((rol, texto) -> {
            try {
                assertThat(contenidoPara(rol)).contains(texto);
            } catch (Exception ex) {
                throw new AssertionError("No se encontró el panel esperado para " + rol, ex);
            }
        });

        assertThat(contenidoPara("CAJERO")).doesNotContain("Pistas registradas");
        assertThat(contenidoPara("COORDINADOR_PISTAS")).doesNotContain("Tarifas activas");
        assertThat(contenidoPara("TECNICO_MANTENIMIENTO")).doesNotContain("Tarifas activas");
        assertThat(contenidoPara("GERENTE")).doesNotContain("Ver pistas");
        assertThat(contenidoPara("RECEPCIONISTA")).doesNotContain("Usuarios activos");
        assertThat(contenidoPara("CLIENTE")).doesNotContain("Usuarios activos");
    }

    @Test
    @DisplayName("RBAC-03 | Las URLs directas no autorizadas devuelven 403 para cada rol.")
    void urlsDirectasNoAutorizadasSon403() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        Tarifa tarifa = tarifaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        String idPista = String.valueOf(pista.getId());
        String idTarifa = String.valueOf(tarifa.getId());

        Map<String, String[]> denegados = Map.of(
                "RECEPCIONISTA", new String[]{"/usuarios", "/pistas/nueva", "/tarifas/nueva",
                        "/pistas/" + idPista + "/editar", "/tarifas/" + idTarifa + "/editar"},
                "CAJERO", new String[]{"/pistas", "/pistas/nueva", "/usuarios", "/tarifas/nueva"},
                "COORDINADOR_PISTAS", new String[]{"/tarifas", "/tarifas/nueva", "/usuarios", "/pistas/nueva"},
                "TECNICO_MANTENIMIENTO", new String[]{"/tarifas", "/tarifas/nueva", "/usuarios", "/pistas/nueva"},
                "GERENTE", new String[]{"/pistas", "/tarifas", "/usuarios", "/pistas/nueva", "/tarifas/nueva"},
                "CLIENTE", new String[]{"/usuarios", "/pistas/nueva", "/tarifas/nueva",
                        "/pistas/" + idPista + "/editar", "/tarifas/" + idTarifa + "/editar"}
        );

        denegados.forEach((rol, urls) -> {
            try {
                MockHttpSession sesion = sesionComoRol(rol);
                for (String url : urls) {
                    mockMvc.perform(get(url).session(sesion))
                            .andExpect(status().isForbidden());
                }
            } catch (Exception ex) {
                throw new AssertionError("Acceso no denegado para el rol " + rol, ex);
            }
        });
    }

    @Test
    @DisplayName("RBAC-04 | Las operaciones POST no autorizadas se rechazan también en backend.")
    void operacionesPostNoAutorizadasSon403() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        String[] rolesSinEscritura = {"RECEPCIONISTA", "CAJERO", "COORDINADOR_PISTAS",
                "TECNICO_MANTENIMIENTO", "GERENTE", "CLIENTE"};

        for (String rol : rolesSinEscritura) {
            MockHttpSession sesion = sesionComoRol(rol);
            mockMvc.perform(post("/tarifas")
                            .with(csrf())
                            .session(sesion)
                            .param("nombre", "Tarifa no autorizada")
                            .param("duracionMinutos", "30")
                            .param("precio", "1000"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/pistas/" + pista.getId())
                            .with(csrf())
                            .session(sesion)
                            .param("codigo", "P-NO-AUTORIZADA")
                            .param("capacidad", "4")
                            .param("estado", "DISPONIBLE"))
                    .andExpect(status().isForbidden());
        }

        String[] rolesSinEstado = {"RECEPCIONISTA", "CAJERO", "COORDINADOR_PISTAS", "GERENTE", "CLIENTE"};
        for (String rol : rolesSinEstado) {
            MockHttpSession sesion = sesionComoRol(rol);
            mockMvc.perform(post("/pistas/" + pista.getId() + "/estado")
                            .with(csrf())
                            .session(sesion)
                            .param("estado", "DISPONIBLE"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("RBAC-05 | El técnico solo puede marcar MANTENIMIENTO; no puede habilitar la pista.")
    void tecnicoSoloPuedeMarcarMantenimiento() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-01").orElseThrow();
        MockHttpSession sesion = sesionComoRol("TECNICO_MANTENIMIENTO");

        mockMvc.perform(post("/pistas/" + pista.getId() + "/estado")
                        .with(csrf())
                        .session(sesion)
                        .param("estado", "MANTENIMIENTO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pistas"));

        entityManager.flush();
        entityManager.clear();
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.MANTENIMIENTO);

        mockMvc.perform(post("/pistas/" + pista.getId() + "/estado")
                        .with(csrf())
                        .session(sesion)
                        .param("estado", "DISPONIBLE"))
                .andExpect(status().isForbidden());

        entityManager.flush();
        entityManager.clear();
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.MANTENIMIENTO);
    }

    @Test
    @DisplayName("RBAC-06 | El administrador sí puede devolver una pista a DISPONIBLE.")
    void administradorPuedeRestaurarDisponibilidad() throws Exception {
        Pista pista = pistaRepository.findByCodigo("P-03").orElseThrow();
        MockHttpSession sesion = sesionComoRol("ADMIN_GENERAL");

        mockMvc.perform(post("/pistas/" + pista.getId() + "/estado")
                        .with(csrf())
                        .session(sesion)
                        .param("estado", "DISPONIBLE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pistas"));

        entityManager.flush();
        entityManager.clear();
        assertThat(pistaRepository.findById(pista.getId()).orElseThrow().getEstado())
                .isEqualTo(PistaEstado.DISPONIBLE);
    }

    @Test
    @DisplayName("RBAC-07 | El cliente solo ve sus datos, pistas disponibles y tarifas activas.")
    void clienteSoloConsultaSusPropiosDatos() throws Exception {
        MockHttpSession sesion = sesionComoRol("CLIENTE");

        MvcResult perfil = mockMvc.perform(get("/mi-perfil")
                        .param("id", "999")
                        .session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil/mi-perfil"))
                .andReturn();
        String html = perfil.getResponse().getContentAsString();
        assertThat(html).contains("cliente@boloadmin.test").doesNotContain("admin@boloadmin.test");

        MvcResult pistas = mockMvc.perform(get("/pistas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("pistas/disponibilidad"))
                .andReturn();
        @SuppressWarnings("unchecked")
        List<Pista> visibles = (List<Pista>) pistas.getModelAndView().getModel().get("pistas");
        assertThat(visibles).isNotEmpty()
                .allMatch(pista -> pista.getEstado() == PistaEstado.DISPONIBLE);

        MvcResult tarifas = mockMvc.perform(get("/tarifas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("tarifas/disponibles"))
                .andReturn();
        @SuppressWarnings("unchecked")
        List<Tarifa> activas = (List<Tarifa>) tarifas.getModelAndView().getModel().get("tarifas");
        assertThat(activas).isNotEmpty().allMatch(Tarifa::isActiva);
    }

    @Test
    @DisplayName("RBAC-08 | Los permisos se mantienen tras cerrar sesión e iniciar nuevamente.")
    void permisosPersistenTrasLogoutYLogin() throws Exception {
        MockHttpSession primeraSesion = sesionComoRol("TECNICO_MANTENIMIENTO");
        mockMvc.perform(get("/pistas").session(primeraSesion)).andExpect(status().isOk());
        mockMvc.perform(get("/tarifas").session(primeraSesion)).andExpect(status().isForbidden());
        mockMvc.perform(post("/logout").with(csrf()).session(primeraSesion))
                .andExpect(status().is3xxRedirection());

        MockHttpSession segundaSesion = sesionComoRol("TECNICO_MANTENIMIENTO");
        mockMvc.perform(get("/pistas").session(segundaSesion)).andExpect(status().isOk());
        mockMvc.perform(get("/tarifas").session(segundaSesion)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RBAC-09 | Las contraseñas de los siete usuarios se almacenan con hash BCrypt.")
    void contrasenasEstanHasheadasConBCrypt() {
        CREDENCIALES.forEach((rol, credenciales) -> {
            Usuario usuario = usuarioRepository.findByCorreo(credenciales[0]).orElseThrow();
            assertThat(usuario.getClaveHash()).startsWith("$2");
            assertThat(passwordEncoder.matches(credenciales[1], usuario.getClaveHash())).isTrue();
        });
    }

    @Test
    @DisplayName("RBAC-10 | Sin sesión, el sistema redirige al inicio de sesión.")
    void sinSesionRedirigeAlLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("RBAC-11 | El acceso denegado muestra la página personalizada.")
    void accesoDenegadoMuestraPaginaPersonalizada() throws Exception {
        MockHttpSession sesion = sesionComoRol("CAJERO");
        mockMvc.perform(get("/pistas").session(sesion))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/acceso-denegado"));
    }

    private String contenidoPara(String rol) throws Exception {
        String[] credenciales = CREDENCIALES.get(rol);
        MockHttpSession sesion = sesionComo(credenciales[0], credenciales[1]);
        return mockMvc.perform(get("/dashboard").session(sesion))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private MockHttpSession sesionComoRol(String rol) throws Exception {
        String[] credenciales = CREDENCIALES.get(rol);
        return sesionComo(credenciales[0], credenciales[1]);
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
