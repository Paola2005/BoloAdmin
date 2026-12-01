# Documentación técnica — BoloAdmin Sprint 3

Fecha: 2026-11-26  
Versión de la aplicación: `BoloAdmin-1.jar` (Spring Boot 4.2.0, Java 21).

---

## 1. Arquitectura y restricciones

- **MVC clásico**: `@Controller`, Thymeleaf y Bootstrap 5. No hay `@RestController`, APIs REST ni Servlets manuales.
- **Sin capa Service**: cada controlador inyecta directamente los repositorios Spring Data JPA que necesita.
- **Persistencia**: JPA + MySQL 8. `spring.jpa.hibernate.ddl-auto=validate` contrasta entidades contra `db/schema.sql`; `spring.jpa.open-in-view=false` obliga a usar relaciones `EAGER` o cargar datos en el controlador.
- **Seguridad**: Spring Security con formulario de login, BCrypt, `SecurityFilterChain` y `@PreAuthorize`. Las vistas usan `sec:authorize` solo como refuerzo visual.
- **SQL de inicialización**: `spring.sql.init.mode=always`; `schema.sql` crea/actualiza tablas. La aplicación **no carga datos de demostración**: `data.sql` existe únicamente en `src/test/resources/db` para las pruebas.
- **Capa de movimiento**: `static/css/motion.css` y `static/js/motion.js` se cargan después de los estilos base y respetan `prefers-reduced-motion`; detalles y evidencias en `docs/evidencias/motion/README.md`.

---

## 2. Estructura de código relevante

| Capa | Archivos Sprint 3 |
|---|---|
| Dominio | `domain/Pago.java`, `domain/MedioPago.java`, `domain/Reserva.java`, `domain/Pista.java`, `domain/Tarifa.java`. |
| DTO | `controller/dto/PagoForm.java`, `controller/dto/ReporteReservaFila.java`, `controller/dto/OcupacionPistaFila.java`. |
| Repositorios | `repository/PagoRepository.java`, `repository/ReservaRepository.java`, `repository/PistaRepository.java`. |
| Controladores | `controller/PagoController.java`, `controller/ReporteController.java`, `controller/DashboardController.java`, `controller/RecepcionReservasController.java`. |
| Seguridad | `security/SecurityConfig.java` (reglas `/pagos/**` y `/reportes/**`). |
| Vistas | `templates/pagos/{list,form,reserva}.html`, `templates/reportes/{ingresos,reservas,ocupacion}.html`, `templates/dashboard.html`, `templates/fragments/nav.html`, `templates/reservas/detalle.html`. |
| SQL | `src/main/resources/db/schema.sql`, `db/clever-cloud.sql`. |
| Pruebas | `src/test/java/com/example/boloadmin/Sprint3Tests.java` (15 escenarios). |

---

## 3. Modelo de pagos

`pagos` tiene `id_pago`, `id_reserva` (FK), `valor DECIMAL(12,2)`, `fecha_pago DATETIME(6)`, `medio_pago` y `estado VARCHAR(20) NOT NULL DEFAULT 'PAGADO'`. CHECK garantiza `valor > 0`, medio en `EFECTIVO`, `TARJETA`, `TRANSFERENCIA` y estado en `PAGADO`, `PENDIENTE`. Hay índices por reserva y por fecha. El campo `estado` se añadió tras la auditoría porque el Plan de Trabajo lo definía en la entidad `Pago`.

Reglas de negocio aplicadas en `PagoController`:

1. La reserva existe y no está `CANCELADA` ni `FINALIZADA`.
2. El valor es `> 0`.
3. El total de la reserva es `tarifa.precio` (Q9).
4. Todo pago nuevo nace `PAGADO`.
5. `pagado = SUM(pagos.valor WHERE estado='PAGADO')`; `saldo = max(total − pagado, 0)`.
6. No se permite pagar si `saldo = 0` ni con valor mayor al saldo.
7. `fechaPago = LocalDateTime.now()` al registrar; el usuario no la envía.
8. `POST /pagos/{id}/estado` permite a ADMIN_GENERAL y CAJERO marcar un abono como `PAGADO` o `PENDIENTE`. Confirmar un abono que haría superar el total es rechazado.

No se eliminan pagos: el historial de cobros y sus cambios de estado quedan persistidos. Cada abono tiene un comprobante consultable.

---

## 4. Endpoints MVC

| Ruta | Método | Roles | Vista / respuesta |
|---|---|---|---|
| `/pagos` | GET | ADMIN_GENERAL, CAJERO | `pagos/list`; filtro opcional `q` por código de reserva. |
| `/pagos/nuevo` | GET | ADMIN_GENERAL, CAJERO | `pagos/form`; parámetro opcional `reserva`. |
| `/pagos` | POST | ADMIN_GENERAL, CAJERO | Guarda y redirige a `/pagos/reserva/{id}`; con errores vuelve al formulario. |
| `/pagos/reserva/{id}` | GET | ADMIN_GENERAL, CAJERO | `pagos/reserva` con total, pagado, saldo y estado. |
| `/pagos/{id}/estado` | POST | ADMIN_GENERAL, CAJERO | Marca el abono como `PAGADO` o `PENDIENTE` y redirige a la reserva. |
| `/pagos/{id}/comprobante` | GET | ADMIN_GENERAL, CAJERO | Comprobante interno de caja, imprimible. |
| `/reportes/ingresos` | GET | ADMIN_GENERAL, GERENTE | `reportes/ingresos`; parámetros `desde`, `hasta`. |
| `/reportes/reservas` | GET | ADMIN_GENERAL, GERENTE | `reportes/reservas`; parámetros `desde`, `hasta`. |
| `/reportes/ocupacion` | GET | ADMIN_GENERAL, GERENTE | `reportes/ocupacion`; sin filtros usa la fecha actual. |
| `/recepcion/reservas/{id}` | GET | ADMIN_GENERAL, RECEPCIONISTA | Muestra estado de pago; botón a `/pagos/reserva/{id}` solo para administrador. |

Todas las peticiones POST requieren token CSRF. Las consultas con filtros usan `@DateTimeFormat(iso = DATE)` y consultas parametrizadas; no se concatena SQL.

---

## 5. Cálculo de reportes

### Ingresos

- Sin fechas: `findAllByOrderByFechaPagoDesc()` y `totalGeneral()`.
- Con fechas: rango semiabierto `[desde 00:00, (hasta+1) 00:00)` usando `findEntre` y `totalEntre`.
- El total es `SUM(valor)` de los pagos incluidos; nunca un valor estimado.
- Si `desde > hasta`, se muestra error y total 0.

### Reservas

- `findByFechaBetweenOrderByFechaAscHoraInicioAsc` dentro del rango; sin filtros, todo el histórico.
- Para cada reserva se calcula total, pagado, saldo y estado.
- Los agregados del encabezado suman esas mismas filas.

### Ocupación

- Inventario real desde `PistaRepository`. Clasificación: `DISPONIBLE`, `OCUPADA`/`RESERVADA`, `FUERA_DE_SERVICIO`, `MANTENIMIENTO`.
- Reservas del periodo agrupadas por `pista + fecha` y resumen por pista.
- Los estados contabilizados son `CONFIRMADA`, `EN_CURSO`, `FINALIZADA` y `CANCELADA`.
- Sin filtros, `desde = hasta = LocalDate.now()`.

---

## 6. Seguridad por capas

| Capa | Mecanismo |
|---|---|
| URL | `SecurityConfig` protege `/pagos/**` con `hasAnyRole('ADMIN_GENERAL','CAJERO')` y `/reportes/**` con `hasAnyRole('ADMIN_GENERAL','GERENTE')`. |
| Método | `@PreAuthorize` en `PagoController` y `ReporteController` con las mismas reglas. |
| Vista | `sec:authorize` en el menú, botones y paneles; jamás es la única barrera. |
| Datos | Los filtros y búsquedas pasan por repositorios parametrizados. Las contraseñas se guardan con BCrypt. |

Verificación real: gerente 403 en `/pagos`, cajero 403 en reportes, recepción y cliente 403 en `/pagos`, cajero 200 en `/pagos`, admin 200 en reportes. Detalle en `docs/rbac/matriz-permisos.md`.

---

## 7. Base de datos y despliegue

Desarrollo local:

```powershell
Get-Content -Raw db\create-database.sql | & C:\mysql\bin\mysql.exe -u root --password=
.\mvnw.cmd spring-boot:run
```

Render.com:

- `render.yaml` define un web service Docker en `plan: free`; la base MySQL es externa y se pedirá al crear el blueprint.
- Render no ofrece runtime Java nativo, por eso se usa `Dockerfile` multi-etapa con JDK 21.
- Render no ofrece MySQL gratuito: el servicio privado con disco es de pago y se eliminó del blueprint.
- El blueprint aplica `BOLOADMIN_PROFILE=render` y pide `MYSQL_ADDON_HOST`, `MYSQL_ADDON_PORT`, `MYSQL_ADDON_DB`, `MYSQL_ADDON_USER` y `MYSQL_ADDON_PASSWORD` con `sync: false`. Como alternativa, el perfil acepta `BOLOADMIN_DB_URL`, `BOLOADMIN_DB_USER` y `BOLOADMIN_DB_PASSWORD`.
- El perfil `render` usa `server.port=${PORT:8080}` y `spring.sql.init.data-locations` sin archivos de datos: **no hay precarga**.
- Después del primer arranque se crea manualmente el usuario administrador con BCrypt.

Clever Cloud:

```powershell
Get-Content -Raw db\clever-cloud.sql | & mysql `
  --host=$env:MYSQL_ADDON_HOST `
  --port=$env:MYSQL_ADDON_PORT `
  --user=$env:MYSQL_ADDON_USER `
  --password=$env:MYSQL_ADDON_PASSWORD `
  $env:MYSQL_ADDON_DB

clever env set BOLOADMIN_PROFILE clevercloud
```

`db/clever-cloud.sql` se ejecutó dos veces sobre una base limpia en MySQL 8.0.46 con código de salida 0 en ambas; no duplicó tablas ni datos de demostración.

---

## 8. Pruebas y evidencias

```powershell
.\mvnw.cmd -B -Dtest=Sprint3Tests test   # 23/23
.\mvnw.cmd -B test                       # 73/73
.\mvnw.cmd -B -DskipTests package        # jar
java -jar target\BoloAdmin-1.jar
```

`Sprint3Tests` usa MySQL real (`boloadmin_test`), `MockMvc`, sesiones autenticadas con CSRF y `flush()`/`clear()` para comprobar que los datos salen del contexto de persistencia. Cada método es transaccional y revierte sus datos.

- Resultados y smoke HTTP: `docs/sprint-3/verificacion.md`.
- Decisiones previas: `docs/sprint-3/revision-sdd.md`.
- Capturas reales: `docs/evidencias/sprint-3/`.
- Manual de usuario: `docs/manual-usuario.md`.

---

## 9. Solución de problemas

| Síntoma | Causa probable | Acción |
|---|---|---|
| La app no arranca y Hibernate falla en `validate` | La base no coincide con `schema.sql`. | Ejecutar `schema.sql` / `clever-cloud.sql` y revisar columnas de `reservas` y `pagos`. |
| Un pago válido es rechazado por “supera el saldo” | La reserva ya está pagada o el valor supera `tarifa.precio − pagos`. | Consultar `/pagos/reserva/{id}` y ajustar el valor. |
| 403 al abrir pagos o reportes | El rol no está autorizado para esa ruta. | Revisar la matriz RBAC; iniciar sesión con un rol permitido. |
| El reporte de ingresos muestra 0 | No hay pagos en el rango o se usó una fecha futura. | Usar **Limpiar** para ver el histórico. |
| Las capturas muestran fechas con `T` | Se está usando un JAR antiguo. | Reconstruir con `package` y reiniciar; las vistas usan el mapa `fechasPago`. |
