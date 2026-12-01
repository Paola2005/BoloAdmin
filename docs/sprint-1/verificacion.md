# Sprint 1 — Verificación final

Fecha: 2026-11-20  
Estado: **SPRINT 1 COMPLETO Y VERIFICADO; LANDING Y RESERVAS VERIFICADAS POSTERIORMENTE**

La revisión SDD previa a cada funcionalidad está documentada en [`revision-sdd.md`](revision-sdd.md). La fuente de verdad de requisitos es [`../sdd/especificacion-sdd.md`](../sdd/especificacion-sdd.md).

---

## 1. Entorno

| Elemento | Resultado |
|----------|-----------|
| Sistema | Windows 11 |
| JDK | Oracle Java 21.0.10 LTS |
| Maven Wrapper | Apache Maven 3.10.1 (`.\mvnw.cmd -version`) |
| MySQL | 8.0.46, servicio `MySQL80`, puerto 3306 |
| Spring Boot | 4.2.0 |
| Codificación | UTF-8, zona `America/Bogota` |

Se usa **MySQL** porque el plan permite MySQL o PostgreSQL y MySQL está disponible localmente. PostgreSQL no fue seleccionado.

---

## 2. Base de datos

Script ejecutado: `db/create-database.sql`

```powershell
Get-Content -Raw db\create-database.sql | & C:\mysql\bin\mysql.exe -u root --password=
```

| Base | Uso |
|------|-----|
| `boloadmin` | Desarrollo |
| `boloadmin_test` | Pruebas automatizadas |

Usuario de aplicación: `boloadmin` / `boloadmin` (definido en `application-local.properties`, ignorado por Git).

Esquema creado por `src/main/resources/db/schema.sql`:

- `usuarios` con correo único, `clave_hash`, `rol` y `activo`.
- `clientes` con relación opcional a `usuarios` (Q1 abierta).
- `pistas` con `codigo` único, `capacidad > 0`, `estado` y `descripcion`.
- `tarifas` con `duracion_minutos > 0`, `precio > 0` y `activa`.

Hibernate usa `ddl-auto=validate`, por lo que el esquema SQL y las entidades están alineados.

Datos semilla de `src/main/resources/db/data.sql`:

- 7 usuarios, uno por rol, con contraseñas hasheadas con BCrypt.
- 4 pistas ficticias `P-01`…`P-04` (incluye `MANTENIMIENTO` y `FUERA_DE_SERVICIO`).
- 4 tarifas, una de ellas inactiva.

---

## 3. Compilación y pruebas automatizadas

### Compilación

```powershell
.\mvnw.cmd -B -DskipTests compile
```

Resultado: `BUILD SUCCESS`.

### Suite completa

```powershell
.\mvnw.cmd -B test
```

Resultado final:

```text
Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Detalle:

| Clase | Pruebas | Resultado |
|-------|---------|-----------|
| `BoloAdminApplicationTests` | 1 | OK — contexto Spring con MySQL y perfil `local`. |
| `Sprint1AcceptanceTests` | 14 | OK — escenarios Given/When/Then del Sprint 1. |
| `RbacAuthorizationTests` | 11 | OK — siete roles, URLs directas, POST, técnico, cliente y 403. |

Escenarios cubiertos:

| SDD | Escenario | Prueba |
|-----|-----------|--------|
| SDD-01 | Login válido muestra panel | `loginConCredencialesValidasMuestraPanel` |
| SDD-01 | Login inválido muestra error | `loginConCredencialesInvalidasMuestraError` |
| SDD-01 | Usuario inactivo no autentica | `usuarioInactivoNoPuedeIniciarSesion` |
| SDD-17 | Recepcionista no accede a usuarios | `recepcionistaNoPuedeAccederAUsuarios` |
| SDD-17/RBAC | Cliente accede solo a sus consultas permitidas | `clienteAccedeSoloASusConsultasPermitidas` |
| SDD-17 | Administrador accede a usuarios | `administradorPuedeAccederAUsuarios` |
| SDD-02/19 | Pista válida se persiste | `crearPistaValidaLaPersiste` |
| SDD-02 | Código duplicado se rechaza | `codigoDuplicadoDePistaEsRechazado` |
| SDD-18 | Formulario incompleto no guarda | `formularioIncompletoDePistaNoGuarda` |
| SDD-19 | Reconsulta desde MySQL tras `flush`/`clear` | `persistenciaSeConsultaDesdeBaseDeDatos` |
| SDD-21/RBAC | Técnico marca mantenimiento; no habilita pistas | `tecnicoPuedeMarcarPistaEnMantenimiento` |
| SDD-04 | Tarifa válida queda activa | `crearTarifaValidaQuedaActiva` |
| SDD-18 | Precio cero se rechaza | `tarifaConPrecioCeroEsRechazada` |
| SDD-20 | Filtro con caracteres SQL es dato | `busquedaConCaracteresEspecialesEsSegura` |

Evidencia de arranque en pruebas:

```text
The following 1 profile is active: "local"
Found 4 JPA repository interfaces
Database JDBC URL [jdbc:mysql://127.0.0.1:3306/boloadmin_test...]
Database version: 8.0.46
Global AuthenticationManager configured with UserDetailsService bean with name boloAdminUserDetailsService
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
```

---

## 4. Prueba HTTP real (smoke test)

Aplicación arrancada con:

```powershell
.\mvnw.cmd -B spring-boot:run
```

Arranque verificado:

```text
Tomcat started on port 8080 (http) with context path '/'
Started BoloAdminApplication in 7.097 seconds
```

Resultados con sesión de administrador:

```text
GET /login                              -> 200; contiene 'Iniciar sesión': True
POST /login                             -> 200; URL final: http://localhost:8080/dashboard
GET /dashboard                          -> 200; marcador 'Pistas registradas': True
GET /pistas                             -> 200; marcador 'Nueva pista': True
GET /pistas/nueva                       -> 200; marcador 'Crear pista': True
GET /tarifas                            -> 200; marcador 'Nueva tarifa': True
GET /tarifas/nueva                      -> 200; marcador 'Crear tarifa': True
GET /usuarios                           -> 200; marcador 'Nuevo usuario': True
GET /usuarios/nuevo                     -> 200; marcador 'Crear usuario': True
GET /webjars/bootstrap/.../bootstrap.min.css -> 200
GET /usuarios con recepcionista         -> 403 (esperado)
GET /dashboard con cliente              -> 200; contiene 'Portal de': True
GET /pistas con cliente                 -> 200; vista 'pistas/disponibilidad' (solo DISPONIBLE)
GET /tarifas con cliente                -> 200; vista 'tarifas/disponibles' (solo activas)
GET /usuarios con cliente               -> 403 (esperado)
```

Alta real desde el formulario HTML, incluyendo token CSRF:

```text
POST /pistas -> 200; URL final: http://localhost:8080/pistas
Listado contiene P-SMOKE-01: True
Mensaje flash presente: True
```

El proceso se detuvo al finalizar la verificación; no queda aplicación escuchando en el puerto 8080.

### 4.1 Rediseño visual cyberpunk/neón

Se rediseñó completamente la interfaz sobre los archivos existentes, sin modificar controladores, repositorios, entidades, seguridad, esquema SQL ni lógica de negocio.

| Elemento | Implementación |
|----------|----------------|
| Sistema visual | `src/main/resources/static/css/boloadmin.css` con variables neón, glassmorphism, gradientes, glow y componentes reutilizables. |
| Interacciones | `src/main/resources/static/js/boloadmin.js` con menú móvil, navegación activa, contadores animados, reloj y animaciones de entrada. |
| Layout | `templates/layouts/main.html` con fondo geométrico, shell de aplicación, topbar y contenido. |
| Navegación | `templates/fragments/nav.html` con sidebar futurista, logo, estado del sistema, rol y usuario. |
| Dashboard | `templates/dashboard.html` con hero, tarjetas de indicadores, contadores, donut CSS, barras de capacidad, tablas y tarifas. |
| Módulos | Pistas, tarifas y usuarios con tablas, formularios, badges y acciones rediseñados. |
| Acceso | Login, error y acceso denegado con la misma identidad visual; formularios y CSRF intactos. |

Verificación posterior al rediseño:

```text
.\mvnw.cmd -B test
Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Smoke HTTP con sesión de administrador:

```text
GET /login, /dashboard, /pistas, /pistas/nueva, /tarifas, /tarifas/nueva,
    /usuarios, /usuarios/nuevo, /acceso-denegado -> 200
GET /css/boloadmin.css, /js/boloadmin.js, Bootstrap y Bootstrap Icons -> 200
POST /login -> redirección a /dashboard
POST /pistas/1 (edición sin cambios, con CSRF) -> mensaje 'fue actualizada'
GET /dashboard con cliente -> 200; contiene 'Portal de'
GET /pistas y /tarifas con cliente -> 200; vistas propias de solo lectura
GET /usuarios con cliente -> 403 (esperado)
```

Verificación de layout con Chrome DevTools Protocol:

```text
Escritorio 1440x900: sidebar 272 px, 4 tarjetas, sin overflow horizontal.
Móvil 390x844: sidebar cerrada fuera de pantalla; toggle abre el drawer,
backdrop activo, body bloqueado y cierre correcto.
Pistas, tarifas y usuarios: tablas con scroll interno, sin overflow de página.
Login móvil: una columna, sin overflow horizontal.
```

No se agregaron enlaces ni páginas ficticias para Clientes, Reservas, Turnos, Pagos o Reportes.

---

## 5. Restricciones tecnológicas verificadas

| Restricción | Comprobación |
|-------------|--------------|
| Java 17/21 | `java.version=21`. |
| Spring MVC con `@Controller` | `HomeController`, `AuthController`, `DashboardController`, `PistaController`, `TarifaController`, `UsuarioController`, `PerfilController`. Sin `@RestController`. |
| Thymeleaf + Bootstrap 5 | Vistas en `templates/`; Bootstrap 5.3.3 y Bootstrap Icons 1.11.3 como WebJars; CSS propio en `static/css/boloadmin.css`. |
| Spring Data JPA | 4 repositorios detectados y usados directamente por los controladores. |
| MySQL, sin H2/MongoDB | Driver `mysql-connector-j`; H2 y H2 Console eliminados del `pom.xml`. |
| Spring Security | Autenticación formulario, BCrypt, 7 roles y autorización por ruta/método HTTP. |
| Sin Servlets manuales | No hay clases `HttpServlet`. |
| Sin capa Service | No existe paquete `service`. El `UserDetailsService` es un bean de configuración de seguridad que consulta `UsuarioRepository`. |
| Sin botones muertos | El menú solo muestra módulos implementados. No hay enlaces a reservas, clientes, pagos ni reportes. |

---

## 6. Módulos entregados

| Módulo | Rutas | Funcionalidad |
|--------|-------|---------------|
| Login | `/login`, `/logout`, `/acceso-denegado` | Autenticación con correo/clave, error de credenciales, usuario inactivo, cierre de sesión y rechazo por rol. |
| Panel | `/dashboard` | Indicadores de usuarios activos, pistas, pistas disponibles y tarifas activas; resumen de pistas y tarifas. |
| Pistas | `/pistas`, `/pistas/nueva`, `/pistas/{id}/editar`, `/pistas/{id}/estado` | Listado, búsqueda, alta, edición, validación, código único y cambio de estado por administrador/técnico. |
| Tarifas | `/tarifas`, `/tarifas/nueva`, `/tarifas/{id}/editar` | Listado, búsqueda, alta, edición, validación de precio/duración y activación. |
| Usuarios | `/usuarios`, `/usuarios/nuevo`, `/usuarios/{id}/editar` | Listado, búsqueda, alta, edición, roles, activación/desactivación y clave BCrypt. Exclusivo de administrador general. |

---

## 7. Credenciales de demostración

| Correo | Clave | Rol |
|--------|-------|-----|
| `admin@boloadmin.test` | `admin123` | Administrador general |
| `recepcion@boloadmin.test` | `recep123` | Recepcionista |
| `cajero@boloadmin.test` | `caja123` | Cajero |
| `coordinador@boloadmin.test` | `coord123` | Coordinador de pistas |
| `tecnico@boloadmin.test` | `tecn123` | Técnico de mantenimiento |
| `gerente@boloadmin.test` | `gerente123` | Gerente |
| `cliente@boloadmin.test` | `cliente123` | Cliente |

Son credenciales académicas ficticias, hasheadas en `db/data.sql` y mostradas en el login para facilitar la demostración.

---

## 8. Definition of Done — Sprint 1

- [x] Requisitos EARS y criterios Given/When/Then revisados antes de implementar (`revision-sdd.md`).
- [x] Entidades y enums creados: `Usuario`, `Cliente`, `Pista`, `Tarifa`, `Rol`, `PistaEstado`.
- [x] Repositorios JPA creados y usados directamente por controladores.
- [x] `schema.sql` y `data.sql` ejecutados con `ddl-auto=validate`.
- [x] Login y autorización por 7 roles funcionando.
- [x] Maestros de pistas, tarifas y usuarios funcionando con MySQL.
- [x] Validaciones y mensajes de error visibles en los formularios.
- [x] Consultas parametrizadas y búsquedas tratadas como datos.
- [x] 26 pruebas ejecutadas sin fallos.
- [x] Smoke HTTP de todas las rutas y de un alta real con CSRF.
- [x] Documentación SDD y de verificación actualizada.
- [x] Sin dependencias prohibidas ni funcionalidades simuladas en el alcance del Sprint 1.

---

## 9. Sprint Review

Se demuestra:

1. Arranque de la aplicación y acceso a `http://localhost:8080/login`.
2. Login con `admin@boloadmin.test` / `admin123` y panel con indicadores.
3. Alta de una pista desde el formulario, con validación, mensaje flash y persistencia en MySQL.
4. Edición de tarifa y usuario.
5. Restricción por rol: un recepcionista recibe 403 al intentar `/usuarios`.
6. Cambio de estado de pista por el técnico.
7. Ejecución de `.\mvnw.cmd -B test` con 26 pruebas en verde.

---

## 10. Sprint Retrospective

- **Funcionó:** MySQL + `ddl-auto=validate` detectó tempranamente cualquier desvío entre entidades y esquema; las pruebas con sesión real de login validaron el flujo completo de seguridad; Thymeleaf inyectó el token CSRF automáticamente en los formularios con `th:action`.
- **Dificultades resueltas:** Boot 4 cambió la ubicación de `AutoConfigureMockMvc` al paquete `org.springframework.boot.webmvc.test.autoconfigure`; Jakarta Validation usa `fraction` en `@Digits`; el token CSRF quedó duplicado al declararlo manualmente y se corrigió eliminando esas declaraciones.
- **Mejora aplicada:** se conservaron las preguntas abiertas Q1…Q14 sin inventar reglas de negocio; no se agregaron enlaces a módulos futuros.

---

## 11. Estado de preguntas abiertas

Q1, Q2, Q3, Q4, Q5, Q6, Q7, Q8, Q9, Q10, Q11, Q12, Q13 y Q14 permanecen documentadas en la especificación SDD.

Impacto en este sprint:

- **Q1:** `Cliente.usuario` se creó nullable; el cliente tiene un portal de solo lectura con `/mi-perfil`, `/pistas` y `/tarifas`, pero aún no hay módulo CRUD de clientes.
- **Q2:** se incluyeron `MANTENIMIENTO` y `FUERA_DE_SERVICIO`, pero no se definió semántica de reservas.
- **Q11:** se usaron pistas ficticias identificadas como tales en `data.sql`.

El Sprint 2 no debe comenzar hasta confirmar las preguntas que afectan reservas y disponibilidad (Q2, Q4, Q5, Q6).

---

## 12. Refuerzo RBAC posterior al cierre del Sprint 1

Las cifras y expectativas anteriores quedan actualizadas por la corrección de autorización documentada en [`../rbac/informe-rbac.md`](../rbac/informe-rbac.md).

- Suite completa: **26 pruebas**, 0 fallos, 0 errores.
- Matriz aplicada: [`../rbac/matriz-permisos.md`](../rbac/matriz-permisos.md).
- Paneles diferenciados para los siete roles.
- Cliente: `/pistas` y `/tarifas` en vistas propias de solo lectura, `/mi-perfil` sin ID y `/usuarios` denegado.
- Técnico: `MANTENIMIENTO` permitido; `DISPONIBLE` devuelve 403 y no modifica el dato.
- Gerente: solo indicadores agregados; sin acceso a listados operativos.
- Smoke HTTP real con los siete roles: todos los accesos permitidos devolvieron 200 y todos los denegados devolvieron 403.
- Sin sesión: `/dashboard` redirige a `/login`.
- `/acceso-denegado` muestra la página personalizada con estado 403 también cuando el forward conserva un POST.

Persistencia confirmada con Spring Data JPA sobre MySQL: 4 repositorios `JpaRepository`, entidades `@Entity`, `ddl-auto=validate` y sin `JdbcTemplate`, `EntityManager`, H2 ni MongoDB en código de producción.

---

## 13. Extensión posterior: Landing pública y reservas reales

Las secciones 1…12 conservan el estado del cierre del Sprint 1. Después se agregó la Landing pública, el registro de clientes y el módulo de reservas; las cifras vigentes son las de esta sección.

### 13.1 Suite automatizada vigente

```powershell
.\mvnw.cmd -B test
```

```text
Tests run: 37, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Clase | Pruebas | Resultado |
|-------|---------|-----------|
| `BoloAdminApplicationTests` | 1 | OK. |
| `LandingYReservasTests` | 11 | OK — Landing, JPA, legales, registro, errores de campo, login→reservas, doble reserva, recepción y cancelación. |
| `RbacAuthorizationTests` | 11 | OK — RBAC original conservado. |
| `Sprint1AcceptanceTests` | 14 | OK — criterios originales del Sprint 1. |

### 13.2 Esquema y persistencia

- Se agregó la tabla `reservas` a `db/schema.sql` y `db/clever-cloud.sql` con `slot_key` UNIQUE y estado `CONFIRMADA`/`CANCELADA`.
- Hay **5 repositorios** `JpaRepository`: `Usuario`, `Cliente`, `Pista`, `Tarifa` y `Reserva`.
- Se mantiene `ddl-auto=validate`, MySQL 8 y ausencia de H2, MongoDB, `JdbcTemplate`, Servlets manuales, `@RestController` y capa `Service`.
- Los horarios se configuran en `boloadmin.reservas.horarios`; `horaFin` se deriva de `Tarifa.duracionMinutos`.

### 13.3 Smoke HTTP real

```text
GET /, /privacidad, /terminos, /registro, /login              -> 200
GET /css/landing.css, /js/landing.js, /images/*.svg           -> 200
POST /registro inválido                                       -> 200 con errores de campo
POST /registro válido                                         -> 302 a /login?registro
GET /reservas sin sesión                                      -> 302 a /login
POST /login con solicitud guardada                            -> 302 a /reservas?continue
POST /reservas                                                -> 302; reserva confirmada
POST /reservas (mismo bloque)                                 -> 200 con error de horaInicio
POST /reservas/{id}/cancelar                                  -> 302; bloque liberado
POST /reservas (mismo bloque liberado)                        -> 302; re-reserva
GET /recepcion/reservas como recepción                        -> 200; reserva visible
GET /recepcion/reservas como cliente                          -> 403
GET /dashboard, /pistas, /tarifas, /usuarios como admin       -> 200
GET /usuarios como cliente                                    -> 403
```

Resultado: **SMOKE HTTP: TODO OK**.

La aplicación quedó disponible en `http://localhost:8080` al finalizar esta verificación.

### 13.4 Verificación visual responsive

Chrome DevTools Protocol, 1440×900 y 390×844:

```text
Escritorio: menú visible, toggler oculto, sin overflow horizontal.
Móvil: toggler visible, menú colapsado, apertura y cierre por ancla correctos.
Ambos: hero exacto, 2 pistas JPA, 3 tarifas JPA, 4 servicios, 3 pasos,
5 imágenes SVG cargadas, 5 anclas válidas, CTAs a /reservas, footer legal,
año dinámico y sin errores JS.
```

Detalle y capturas: [`../landing/verificacion-landing.md`](../landing/verificacion-landing.md).
