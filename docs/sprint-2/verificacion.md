# Sprint 2 — Verificación funcional y evidencias

Fecha de verificación: 24 de noviembre de 2026.

Este documento cierra el Sprint 2. Cubre **SDD-05 a SDD-12** con 13 pruebas ejecutadas de verdad, un smoke HTTP real contra MySQL 8 y una comprobación de persistencia después de reiniciar la aplicación. No se avanza a pagos, saldos ni reportes.

---

## 1. Entorno verificado

| Elemento | Valor |
|---|---|
| JDK | 21.0.10 |
| Spring Boot | 4.2.0 |
| Base de pruebas | `jdbc:mysql://127.0.0.1:3306/boloadmin_test` |
| Base del smoke | `boloadmin` (perfil `local`) |
| MySQL | `8.0.46` |
| Aplicación | `http://localhost:8080`, arrancada con `.\mvnw.cmd -B spring-boot:run` |

Restricciones comprobadas sobre `src/main/java` y `pom.xml`:

```
RestController=0  ServiceLayer=0  H2=0  Mongo=0  Controllers=13  Repositories=6
```

No hay `@RestController`, APIs REST, Servlets manuales, capa `Service`, H2 ni MongoDB. Los controladores `@Controller` se comunican directamente con repositorios Spring Data JPA.

---

## 2. Ejecución de pruebas

### Suite obligatoria del Sprint 2

```powershell
.\mvnw.cmd -B -Dtest=Sprint2Tests test
```

Resultado: **Tests run: 13, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**.

### Suite completa

```powershell
.\mvnw.cmd -B test
```

Resultado final: **Tests run: 50, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**.

Desglose por clase:

| Clase | Pruebas |
|---|---:|
| `BoloAdminApplicationTests` | 1 |
| `LandingYReservasTests` | 11 |
| `RbacAuthorizationTests` | 11 |
| `Sprint1AcceptanceTests` | 14 |
| `Sprint2Tests` | 13 |
| **Total** | **50** |

Las 37 pruebas del Sprint 1 siguen pasando sin cambios de comportamiento.

---

## 3. Las 13 pruebas obligatorias

| ID | Prueba | SDD | Resultado |
|---|---|---|---|
| SPRINT2-01 | Cliente válido se registra y aparece en el listado | SDD-05 | PASÓ |
| SPRINT2-02 | Cliente duplicado por correo o por nombre y teléfono es rechazado | SDD-05 | PASÓ |
| SPRINT2-03 | Cliente con campos obligatorios vacíos no se guarda | SDD-05 | PASÓ |
| SPRINT2-04 | Reserva válida genera código `RES-[0-9A-F]{10}` único y queda `CONFIRMADA`; aparece en el listado de recepción | SDD-06 | PASÓ |
| SPRINT2-05 | Cruce `15:30–16:30` frente a `15:00–16:00` se rechaza al crear | SDD-07 | PASÓ |
| SPRINT2-06 | Reserva consecutiva `16:00–17:00` frente a `15:00–16:00` se acepta | SDD-07 | PASÓ |
| SPRINT2-07 | El cruce también se valida al modificar; una franja libre sí se guarda | SDD-09 | PASÓ |
| SPRINT2-08 | Disponibilidad distingue libre, ocupada, mantenimiento y fuera de servicio | SDD-08 | PASÓ |
| SPRINT2-09 | Cancelar cambia el estado, conserva historial y libera la franja | SDD-10 | PASÓ |
| SPRINT2-10 | Una reserva cancelada no puede iniciar turno | SDD-10, SDD-11 | PASÓ |
| SPRINT2-11 | Iniciar turno registra `horaInicioReal`, `EN_CURSO` y pista `OCUPADA` | SDD-11 | PASÓ |
| SPRINT2-12 | Finalizar turno registra `horaFinReal`, `FINALIZADO` y libera pista y franja | SDD-12 | PASÓ |
| SPRINT2-13 | Persistencia real y RBAC de clientes, turnos y disponibilidad | SDD-05…12 | PASÓ |

Las pruebas usan `MockMvc` con sesiones reales de Spring Security, tokens CSRF y `EntityManager.flush()/clear()` para forzar lecturas desde MySQL. Ninguna prueba está marcada como exitosa sin haberse ejecutado.

---

## 4. Smoke HTTP real (cookies + CSRF)

Secuencia ejecutada con `Invoke-WebRequest` y una sesión web real:

1. `GET /login` → token `_csrf` real extraído del formulario.
2. `POST /login` como `recepcion@boloadmin.test` → `GET /dashboard` = 200.
3. `GET /clientes/nuevo` y `POST /clientes` → cliente `smoke.632d2bec@boloadmin.test` (id 8).
4. `GET /recepcion/reservas/nueva` → pista `P-01` (id 1) y tarifa `60 minutos` (id 1) resueltas desde el HTML.
5. `POST /recepcion/reservas` con `2027-01-17`, `15:00–16:00`, 3 jugadores → reserva id 9, código `RES-3F52B59D1C`, estado `Confirmada`.
6. `GET /recepcion/reservas` → el listado muestra el correo del cliente y el código de la reserva.
7. `GET /disponibilidad?fecha=2027-01-17&inicio=15:00&fin=16:00` → `P-01` aparece como **Ocupada**.
8. Login como `coordinador@boloadmin.test`, `POST /turnos/iniciar/9` → turno id 1 en **En curso**, reserva `EN_CURSO`, pista `OCUPADA`.
9. `POST /turnos/1/finalizar` → turno **Finalizado** con hora real, reserva **Finalizada**, pista disponible y `slot_key` liberado.

Salida del smoke:

```
cliente_id=8 fecha=2027-01-17
reserva_id=9 codigo=RES-3F52B59D1C
listado=ok
disponibilidad=ocupada
turno_id=1
SMOKE1 OK code=RES-3F52B59D1C reserva=9 turno=1
```

### Incidencia detectada y corregida

El primer smoke devolvió HTTP 500 en `/recepcion/reservas` porque la plantilla asumía que toda reserva tenía `usuario`. Las reservas creadas desde recepción se asocian a `Cliente` y pueden no tener `usuario`. Se corrigió la vista para resolver el titular con `cliente`, luego `usuario` y finalmente `Sin titular`, y se añadió una aserción en SPRINT2-04 que renderiza el listado con reservas administrativas. El smoke posterior pasó y la suite completa sigue en 50/50.

---

## 5. Persistencia tras reinicio

Se detuvo el proceso de la aplicación, se inició una instancia nueva con el mismo perfil `local` y se volvió a consultar la reserva del smoke con una sesión autenticada:

```
PERSISTENCIA_OK code=RES-3F52B59D1C reserva=9 listener=12280
```

La respuesta volvió a contener el código `RES-3F52B59D1C` y el estado **Finalizada**, confirmando que cliente, reserva, turno y hora real están en MySQL y no dependen de memoria ni de la sesión anterior.

---

## 6. Trazabilidad SDD-05 … SDD-12

| Requisito | Evidencia |
|---|---|
| SDD-05 | SPRINT2-01, 02, 03; CRUD de clientes y duplicados por correo/nombre+teléfono. |
| SDD-06 | SPRINT2-04; código único `RES-` + 10 hexadecimales e índice `UNIQUE`. |
| SDD-07 | SPRINT2-05 y 06; intervalos semiabiertos aplicados al crear y al modificar (SPRINT2-07). |
| SDD-08 | SPRINT2-08 y smoke paso 7; libre/ocupada/mantenimiento/fuera de servicio. |
| SDD-09 | SPRINT2-07; edición con exclusión de la propia reserva. |
| SDD-10 | SPRINT2-09 y 10; cancelación conserva historial y libera franja. |
| SDD-11 | SPRINT2-11 y smoke paso 8; `horaInicioReal`, `EN_CURSO`, pista `OCUPADA`. |
| SDD-12 | SPRINT2-12 y smoke paso 9; `horaFinReal`, `FINALIZADO`, pista `DISPONIBLE`. |

---

## 7. Archivos principales creados o modificados

- `docs/sprint-2/revision-sdd.md` — decisiones Q2…Q6 y trazabilidad.
- `docs/sprint-2/verificacion.md` — este documento.
- `src/test/java/com/example/boloadmin/Sprint2Tests.java` — 13 pruebas reales.
- `src/main/java/com/example/boloadmin/domain/` — `Cliente`, `Reserva`, `ReservaEstado`, `TurnoJuego`, `TurnoEstado`, `PistaEstado.esReservable()`.
- `src/main/java/com/example/boloadmin/repository/` — búsquedas de solape, código único, estados activos y `TurnoJuegoRepository`.
- `src/main/java/com/example/boloadmin/controller/` — `ClienteController`, `RecepcionReservasController`, `DisponibilidadController`, `TurnoController`, `ReservaController`.
- `src/main/java/com/example/boloadmin/controller/dto/` — `ClienteForm`, `ReservaAdminForm`, `DisponibilidadFila`.
- `src/main/resources/db/schema.sql`, `src/main/resources/db/data.sql`, `db/clever-cloud.sql` — esquema, migración idempotente y semilla del cliente demo.
- `src/main/resources/templates/clientes/`, `reservas/`, `turnos/`, `fragments/nav.html`, `dashboard.html` — vistas completas y responsive.
- `README.md` — módulos y credenciales actualizados.

---

## 8. Alcance no incluido

No se implementaron pagos, saldos, consumos, reportes ni Sprint 3. No hay rutas ni botones que prometan esas funciones.