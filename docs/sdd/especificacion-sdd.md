# BoloAdmin — Especificación SDD (fuente de verdad)

Versión: 1.2  
Fecha: 2026-11-26  
Documento base: `Plan_de_Trabajo_BoloAdmin (2).docx` / `.pdf`  
Regla de trabajo: antes de implementar o modificar una funcionalidad se revisa su requisito EARS y sus criterios Given/When/Then. Las dudas `[NECESITA ACLARACIÓN]` y las decisiones tomadas durante los sprints se registran en las secciones 5 y 9. Cuando una decisión no tiene confirmación externa documentada, se marca explícitamente como **decisión implementada pendiente de ratificación**, no como requisite original del plan.

---

## 1. Alcance y restricciones confirmadas

### 1.1 Tecnologías obligatorias
- Java 21 (entorno verificado; Java 17 también permitido por el plan).
- Spring Boot 4.2.0 con controladores `@Controller`.
- Thymeleaf + Bootstrap 5 servido como WebJar.
- Spring Data JPA + MySQL 8.
- Spring Security con autenticación, hash de contraseñas y autorización por rol.

### 1.2 Restricciones tecnológicas
- No se usan APIs REST ni `@RestController`.
- No se programan Servlets manualmente.
- No existe capa `Service`: los controladores MVC invocan directamente los repositorios JPA.
- No se usa H2 ni MongoDB.
- No se cambia la arquitectura del documento base.

### 1.3 Funciones incluidas en el prototipo
Inicio de sesión y control de acceso; pistas; clientes; tarifas; reservas; disponibilidad; turnos de juego; pagos y saldos; reportes de reservas, ocupación e ingresos.

### 1.4 Exclusiones de la primera versión
Pasarelas de pago reales, aplicación móvil nativa, control automático de máquinas, facturación electrónica, programas de puntos/membresías/campanzas.

---

## 2. Roles del sistema

| # | Rol | Responsabilidades principales |
|---|-----|-------------------------------|
| 1 | Administrador general | Usuarios y roles, configuración, pistas, tarifas, consulta total de reservas/pagos/reportes. |
| 2 | Recepcionista | Clientes, creación/edición de reservas, disponibilidad, confirmación/cancelación según políticas. |
| 3 | Cajero | Pagos y abonos, estado de pago, consultas de caja. |
| 4 | Coordinador de pistas | Programación diaria, inicio/finalización de turnos, ocupación y novedades. |
| 5 | Técnico de mantenimiento | Consulta de pistas, novedades y cambio de estado a mantenimiento/disponible según autorización. |
| 6 | Gerente | Indicadores e informes; sin modificar configuraciones operativas restringidas. |
| 7 | Cliente | Portal opcional: información básica y solicitud/consulta de sus propias reservas. |

---

## 3. Requisitos funcionales y criterios de aceptación (SDD-01 … SDD-24)

| ID | Actor / historia | Requisito EARS | Criterio Given/When/Then | Estado |
|----|------------------|----------------|--------------------------|--------|
| SDD-01 | Todos — Inicio de sesión | Cuando el usuario envíe credenciales válidas, el sistema deberá iniciar sesión y mostrar las opciones autorizadas para su rol. | Given un administrador activo. When ingresa correo y clave correctos. Then accede al panel de administración. | **Implementado en Sprint 1.** |
| SDD-02 | Administrador — Gestión de pistas | Cuando el administrador cree o edite una pista con datos válidos, el sistema deberá guardar los cambios. | Given el formulario de pista. When se guardan código y capacidad válidos. Then la pista aparece en el listado. | **Implementado en Sprint 1.** |
| SDD-03 | Administrador — Estado de pista | Mientras una pista esté marcada como `FUERA_DE_SERVICIO` o `MANTENIMIENTO`, el sistema deberá impedir que se confirme una reserva para ella; solo `DISPONIBLE` es reservable. | Given una pista fuera de servicio o en mantenimiento. When se intenta reservar. Then el sistema rechaza la confirmación. | **Implementado en Sprint 2** (Q2 resuelta: ambos estados bloquean). |
| SDD-04 | Administrador — Gestión de tarifas | Cuando el administrador registre una tarifa válida, el sistema deberá permitir consultarla al crear una reserva. | Given una tarifa activa. When se abre el formulario de reserva. Then la tarifa está disponible para selección. | **Implementado en Sprint 1 y seleccionado en reservas en Sprint 2.** |
| SDD-05 | Recepcionista — Registro de cliente | Cuando se envíen los datos obligatorios de un cliente, el sistema deberá guardar el registro si no existe un duplicado según la regla definida. | Given un cliente con datos válidos. When se guarda. Then aparece en el listado de clientes. | **Implementado en Sprint 1/2** (Q3 resuelta: correo normalizado o nombre+teléfono normalizado). |
| SDD-06 | Recepcionista — Crear reserva | Cuando se solicite una reserva con fecha, horario, pista y tarifa válidos, el sistema deberá guardar la reserva con código único en el estado definido. | Given una pista disponible. When se envía una reserva válida. Then se genera un código único y queda `CONFIRMADA`. Alterno: hora fin ≤ hora inicio ⇒ rechazo. | **Implementado en Sprint 2** (Q4 resuelta: no existe flujo `PENDIENTE`). |
| SDD-07 | Sistema — Evitar cruces | Si una reserva activa se solapa con otra reserva de la misma pista, entonces el sistema deberá rechazar la nueva confirmación. | Given una pista reservada 15:00–16:00. When se intenta 15:30–16:30. Then se muestra no disponible. Alterno: 16:00–17:00 se acepta. | **Implementado en Sprint 2** (Q5 resuelta: intervalos semiabiertos `[inicio, fin)`). |
| SDD-08 | Recepcionista — Consultar disponibilidad | Cuando se consulte una fecha y franja horaria, el sistema deberá mostrar únicamente las pistas disponibles para ese intervalo. | Given varias pistas con estados distintos. When se consulta una franja. Then las ocupadas, en mantenimiento o fuera de servicio no aparecen como disponibles. | **Implementado en Sprint 2.** |
| SDD-09 | Recepcionista — Modificar reserva | Mientras una reserva no haya finalizado ni sido cancelada, el sistema deberá permitir modificarla si la nueva franja está disponible. | Given una reserva vigente. When se cambia a horario libre. Then se guardan los nuevos datos. Alterno: franja ocupada ⇒ rechazo sin cambios. | **Implementado en Sprint 2.** |
| SDD-10 | Recepcionista — Cancelar reserva | Cuando se cancele una reserva permitida por las reglas del negocio, el sistema deberá cambiar su estado y liberar la franja. | Given una reserva `CONFIRMADA`. When se cancela. Then queda `CANCELADA`, conserva historial y libera `slot_key`. | **Implementado en Sprint 2** (Q6 resuelta: solo se cancela `CONFIRMADA`). |
| SDD-11 | Coordinador — Iniciar turno | Cuando se inicie un turno asociado a una reserva válida, el sistema deberá registrar la hora real de inicio y el estado `EN_CURSO`. | Given una reserva confirmada. When se inicia el juego. Then se registra la hora de inicio. Alterno: reserva cancelada ⇒ rechazo. | **Implementado en Sprint 2.** |
| SDD-12 | Coordinador — Finalizar turno | Cuando se finalice un turno en curso, el sistema deberá registrar la hora de finalización y liberar la pista para futuras reservas según la disponibilidad. | Given un turno `EN_CURSO`. When se finaliza. Then queda `FINALIZADO` con hora de cierre. | **Implementado en Sprint 2.** |
| SDD-13 | Cajero — Registrar pago | Cuando se registre un pago con valor positivo y una reserva existente, el sistema deberá guardar valor, fecha automática, medio de pago y estado persistido (`PAGADO` por defecto), y permitir consultar su comprobante. | Given una reserva válida. When se registra un pago positivo. Then queda asociado a la reserva con estado `PAGADO` y se puede abrir su comprobante. Alterno: sin reserva ⇒ rechazo. | **Implementado en Sprint 3 y corregido tras auditoría (2026-11-26)** (Q10 resuelta; campo `estado` del plan añadido; comprobante implementado). |
| SDD-14 | Sistema — Validar pago | Si el valor del pago es cero o negativo, o supera el saldo pendiente, entonces el sistema deberá rechazar el registro y explicar el error. | Given el formulario de pago. When se ingresa valor ≤ 0 o mayor al saldo. Then se muestra error claro y no se guarda. | **Implementado en Sprint 3.** |
| SDD-15 | Administrador / Gerente — Consultar ingresos | Cuando se seleccione un rango de fechas, el sistema deberá mostrar los pagos registrados dentro de ese rango y el total real. | Given pagos de varias fechas. When se consulta un rango. Then solo se muestran los pagos incluidos y el total es la suma de esos pagos. | **Implementado en Sprint 3.** |
| SDD-16 | Administrador / Gerente — Reporte de reservas | Cuando se solicite un reporte por fecha o rango, el sistema deberá mostrar código, cliente, pista, horario, estado y total de cada reserva. | Given reservas registradas. When se filtra por fecha. Then la lista coincide con el periodo y muestra importe, pagado y saldo. | **Implementado en Sprint 3.** |
| SDD-17 | Todos — Control de acceso | Mientras un usuario tenga sesión activa, el sistema deberá permitir únicamente las operaciones autorizadas para su rol. | Given un gerente autenticado. When intenta abrir `/pagos`. Then recibe 403 y no ve acciones de caja. | **Implementado en Sprint 1 y reforzado en Sprint 3** (rutas `/pagos/**` y `/reportes/**`). |
| SDD-18 | Sistema — Validación de datos | Cuando un formulario tenga campos obligatorios vacíos o valores fuera de rango, el sistema deberá impedir el guardado y señalar los campos inválidos. | Given un formulario incompleto. When se envía. Then no se guarda y se informa qué corregir. | **Implementado en Sprint 1 y extendido a pagos en Sprint 3.** |
| SDD-19 | Sistema — Persistencia | Cuando se registre o actualice una entidad, el sistema deberá conservar el cambio en la base de datos. | Given un pago registrado. When se reinicia la aplicación. Then el pago y su reserva siguen disponibles. | **Implementado en Sprint 1; verificado con pagos reales en Sprint 3.** |
| SDD-20 | Sistema — Consultas seguras | Cuando se filtren datos introducidos por el usuario, el sistema deberá usar consultas parametrizadas y validar entradas. | Given una cadena con caracteres especiales. When se usa como filtro. Then se trata como dato y no como instrucción SQL. | **Implementado en Sprint 1 y aplicado a pagos/reportes en Sprint 3.** |
| SDD-21 | Técnico / Administrador — Actualizar estado de pista | Cuando el técnico o el administrador cambie el estado de una pista, el sistema deberá guardar el nuevo estado y reflejarlo en la disponibilidad. | Given una pista disponible. When el técnico la cambia a mantenimiento. Then el nuevo estado queda guardado y no aparece como disponible. | **Implementado en Sprint 1** (Q2 resuelta: `MANTENIMIENTO` bloquea reservas; técnico solo puede marcarlo). |
| SDD-22 | Cliente — Consultar reservas propias | Donde el establecimiento habilite el portal de clientes, el sistema permitirá al cliente consultar únicamente sus propias reservas. | Given un cliente autenticado y el portal habilitado. When consulta sus reservas. Then solo aparecen las suyas. | **Implementado en Sprint 2** (Q1 y Q7 resueltas). |
| SDD-23 | Cliente — Solicitar reserva | Donde el establecimiento habilite el portal de clientes, el sistema permitirá al cliente solicitar una reserva. | Given un cliente autenticado y el portal habilitado. When envía una solicitud válida. Then queda registrada, `CONFIRMADA` y puede consultarla. | **Implementado en Sprint 2** (Q8 resuelta: no hay estado `PENDIENTE`). |
| SDD-24 | Cajero — Consultar y confirmar el estado de pago | Cuando se consulte el estado de pago de una reserva, el sistema deberá mostrar el valor pagado y el saldo pendiente; el cajero o el administrador podrán marcar cada abono como `PAGADO` o `PENDIENTE`. | Given una reserva con abono parcial. When el cajero marca un abono como `PENDIENTE`. Then ese abono deja de sumar al pagado y el saldo aumenta; al confirmarlo como `PAGADO` vuelve a sumar. El estado global sigue siendo `Pendiente`, `Abono parcial` o `Pagada`. | **Implementado en Sprint 3 y corregido tras auditoría (2026-11-26)** (Q9 resuelta; estado persistido y cambio restringido a ADMIN_GENERAL/CAJERO). |

> Nota: la tabla anterior conserva los identificadores del plan, pero varios criterios fueron precisados durante los sprints y se registran en la sección 9. Q1…Q11 están cerradas como decisiones implementadas pendientes de ratificación cuando no hay confirmación externa; Q12 y Q13 están fuera de alcance y Q14 sigue pendiente de criterios medibles. La auditoría de 2026-11-26 corrigió el campo `estado` de `Pago`, el comprobante de caja y los enlaces/permisos asociados.

---

## 4. Reglas de negocio ya confirmadas por el documento

1. Cada pista tiene código único y estado operativo definido.
2. Una reserva debe tener cliente, pista, fecha, hora de inicio, hora de fin y tarifa.
3. La hora de fin debe ser posterior a la hora de inicio.
4. No se confirman reservas para pistas fuera de servicio.
5. Una pista no puede tener dos reservas activas que se solapen en el tiempo.
6. Los cambios y cancelaciones conservan un estado claro para consultar el historial.
7. Todo pago debe estar asociado a una reserva existente y tener valor positivo.
8. Precio y duración de la tarifa deben ser positivos.
9. Los códigos de pista y reserva son únicos.

---

## 5. Preguntas abiertas y decisiones confirmadas

| # | Pregunta | Resolución / estado | Requisitos afectados |
|---|---|---|---|
| Q1 | ¿Un cliente tiene un usuario asociado para el portal? | **Resuelta**: `Cliente.id_usuario` opcional; el registro público crea y vincula ambos. | SDD-22, SDD-23. |
| Q2 | ¿`MANTENIMIENTO` es un estado independiente de `FUERA_DE_SERVICIO`? | **Resuelta**: sí; ambos bloquean reservas, solo `DISPONIBLE` es reservable. | SDD-03, SDD-21. |
| Q3 | ¿Qué se considera un cliente duplicado? | **Resuelta**: correo normalizado; sin correo, nombre + teléfono normalizados. | SDD-05. |
| Q4 | ¿Cuándo una reserva queda `PENDIENTE` y cuándo `CONFIRMADA`? | **Resuelta**: no hay flujo `PENDIENTE`; toda reserva nueva se guarda `CONFIRMADA`. | SDD-06, SDD-23. |
| Q5 | ¿Una reserva que inicia exactamente a la hora de fin de otra es válida? | **Resuelta**: sí; intervalos semiabiertos `[inicio, fin)`. `15:00–16:00` vs `15:30–16:30` se rechaza; vs `16:00–17:00` se permite. | SDD-07. |
| Q6 | ¿Qué políticas aplican a la cancelación? | **Resuelta**: solo se cancela `CONFIRMADA`; se conserva historial, `slot_key=null` y se libera la franja. | SDD-10. |
| Q7 | ¿El portal de clientes está habilitado en esta versión? | **Resuelta**: sí, en Sprint 2 (`/reservas`, `/mi-perfil`). | SDD-22, SDD-23. |
| Q8 | ¿Cuál es el flujo de confirmación de solicitudes del cliente? | **Resuelta / no aplica**: no hay solicitudes pendientes; la reserva válida se confirma directamente. | SDD-23. |
| Q9 | ¿Cómo se calcula el valor total de una reserva? | **Resuelta**: `total = tarifa.precio` del bloque; no se multiplica por jugadores. | SDD-15, SDD-24. |
| Q10 | ¿Qué medios de pago se aceptan? | **Resuelta**: `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`. | SDD-13. |
| Q11 | ¿Cuántas pistas tiene el establecimiento y cuál es su capacidad real? | **Cerrada para la demo**: 4 pistas ficticias identificadas en `data.sql` (capacidades 4, 6, 4, 8). | Datos iniciales. |
| Q12 | ¿Se manejan alimentos u otros productos? | **Fuera de alcance**: no se implementa `ProductoConsumo`. | Exclusión de la versión 1. |
| Q13 | ¿Qué políticas aplican a retrasos y devoluciones? | **Pendiente / fuera de alcance**: no hay regla confirmada; no se inventa. | Exclusión de la versión 1. |
| Q14 | Umbrales NFR-04, navegadores NFR-06 y “mensaje comprensible” NFR-01. | **Pendiente**: requiere criterios medibles del documento base. | Requisitos no funcionales. |

---

## 6. Trazabilidad Sprint 1

| Requisito | Módulo | Entregable real del Sprint 1 |
|-----------|--------|------------------------------|
| SDD-01 | Seguridad | `SecurityConfig`, `AuthController`, `templates/login.html`, usuarios semilla con BCrypt en `db/data.sql`. |
| SDD-02 | Pistas | `Pista`, `PistaRepository`, `PistaController`, `templates/pistas/list.html`, `templates/pistas/form.html`. |
| SDD-04 | Tarifas | `Tarifa`, `TarifaRepository`, `TarifaController`, `templates/tarifas/list.html`, `templates/tarifas/form.html`. |
| SDD-17 | Seguridad | Reglas por rol en `SecurityFilterChain`, `templates/acceso-denegado.html`, menú con `sec:authorize`. |
| SDD-18 | Validaciones | Bean Validation en entidades y `UsuarioForm`; `BindingResult` y mensajes en todas las vistas de formulario. |
| SDD-19 | Persistencia | `db/schema.sql`, `db/data.sql`, `ddl-auto=validate`, repositorios JPA y `Sprint1AcceptanceTests`. |
| SDD-20 | Seguridad | Búsquedas `ContainingIgnoreCase` en repositorios; sin SQL dinámico. |
| SDD-21 | Pistas | POST `/pistas/{id}/estado` y badges de estado. Q2 se resolvió en Sprint 2: `MANTENIMIENTO` también bloquea reservas. |

### 6.1 Trazabilidad Sprint 2

| Requisito | Módulo | Entregable real del Sprint 2 |
|-----------|--------|------------------------------|
| SDD-03, SDD-21 | Pistas / reservas | Solo `DISPONIBLE` permite reservar; `MANTENIMIENTO` y `FUERA_DE_SERVICIO` bloquean. |
| SDD-05 | Clientes | Duplicados por correo normalizado o nombre + teléfono normalizado. |
| SDD-06, SDD-23 | Reservas | Código `RES-` + 10 hexadecimales únicos; alta siempre `CONFIRMADA` (Q4/Q8). |
| SDD-07 | Disponibilidad | Solapamiento con intervalos semiabiertos `[inicio, fin)` y `slot_key` UNIQUE (Q5). |
| SDD-08, SDD-09, SDD-10 | Recepción | Consulta de disponibilidad, edición de reservas vigentes y cancelación con historial (Q6). |
| SDD-11, SDD-12 | Turnos | Inicio/fin reales con estados `EN_CURSO`/`FINALIZADO`. |
| SDD-22 | Portal cliente | `/reservas` y `/mi-perfil` solo con datos del usuario autenticado (Q1/Q7). |
| Verificación | Pruebas | `Sprint2Tests` (13/13) y `RbacAuthorizationTests` (11/11). |

### 6.2 Trazabilidad Sprint 3

| Requisito | Módulo | Entregable real del Sprint 3 | Prueba / evidencia |
|-----------|--------|------------------------------|--------------------|
| SDD-13 | Pagos | `MedioPago`, `Pago`, `PagoForm`, `PagoRepository`, `PagoController`, `POST /pagos`, fecha automática. | `Sprint3Tests.pagoValidoSeRegistraConFechaAutomatica`. |
| SDD-14 | Validación de pagos | Rechazo de valor ≤ 0, reserva obligatoria/existente, reserva cancelada, sobrepago y reserva ya pagada. | `pagoCeroEsRechazado`, `pagoNegativoEsRechazado`, `pagoSinReservaEsRechazado`, `saldoPendienteConAbonosParciales`. |
| SDD-15 | Ingresos | `/reportes/ingresos`, filtros por fecha/rango, total real con `PagoRepository.totalEntre`. | `ingresosPorFecha`, `ingresosPorRango`. |
| SDD-16 | Reporte de reservas | `/reportes/reservas`, `ReporteReservaFila`, importe/pagado/saldo por reserva. | `reporteReservas`. |
| SDD-17 | RBAC | `/pagos/**` → ADMIN_GENERAL/CAJERO; `/reportes/**` → ADMIN_GENERAL/GERENTE. | `accesoSinPermisos`; capturas 11 y 12. |
| SDD-18 | Validación | Mensajes en `pagos/form.html` y `BindingResult` en `PagoController`. | Escenarios 2, 3 y 5 de `Sprint3Tests`. |
| SDD-19 | Persistencia | `pagos` en `schema.sql` y `clever-cloud.sql`; verificación tras reinicio con datos reales. | `persistenciaTrasRecargarContexto`; `target/smoke-pago-tras-reinicio.html`. |
| SDD-20 | Consultas seguras | Consultas JPQL parametrizadas y métodos derivados; sin SQL dinámico. | Revisión de `PagoRepository` y `ReporteController`. |
| SDD-24 | Saldo y abonos | `/pagos/reserva/{id}`, `/pagos`, estado de pago en `reservas/detalle.html` y paneles del Dashboard. | `pagosPorReservaMuestranDetalle`, `saldoPendienteConAbonosParciales`; captura 05. |
| Ocupación | Reportes | `/reportes/ocupacion` con pistas registradas/disponibles/ocupadas/fuera de servicio y reservas por pista/fecha. | `reporteOcupacion`; captura 08. |
| Regresión | Todas | 65 pruebas (50 anteriores + 15 nuevas) y smoke HTTP con RBAC. | `mvn test`; `docs/sprint-3/verificacion.md`. |

---

## 7. Requisitos no funcionales (Tabla 9 del plan)

| ID | Categoría | Requisito verificable | Estado en BoloAdmin |
|---|---|---|---|
| NFR-01 | Usabilidad | Formularios identifican campos obligatorios y muestran mensajes comprensibles ante errores. | Implementado; el criterio de “comprensible” sigue pendiente de definición medible (Q14). |
| NFR-02 | Seguridad | Contraseñas no se almacenan en texto plano y las rutas están protegidas según el rol. | Implementado con BCrypt, `SecurityFilterChain` y `@PreAuthorize`; verificado en `RbacAuthorizationTests`. |
| NFR-03 | Integridad | Reservas respetan disponibilidad de pistas y relaciones de BD. | Implementado con `slot_key` UNIQUE, solapes en aplicación y FKs; verificado en `Sprint2Tests`. |
| NFR-04 | Rendimiento | Consultas habituales responden en tiempo razonable; se medirá y registrará. | **Pendiente** de umbral/percentil (Q14). No se inventó una métrica. |
| NFR-05 | Mantenibilidad | Código y requisitos organizados por módulos, con identificador único por requisito. | Implementado: controladores por módulo, SDD-01…24 y trazabilidad. |
| NFR-06 | Compatibilidad | Interfaz utilizable en una versión actual de navegador de escritorio. | Verificado con Chrome headless; versiones concretas pendientes de definir (Q14). |
| NFR-07 | Trazabilidad | Cada requisito tiene criterios de aceptación y evidencia de prueba asociada. | Implementado en `docs/matriz-trazabilidad.md`, con 73 pruebas. |

---

## 8. Desviaciones registradas respecto al plan

Las siguientes decisiones se aplicaron en los sprints y **deben ratificarse** porque no hay evidencia documental de confirmación externa:

| Tema | Plan original | Decisión implementada | Estado |
|---|---|---|---|
| Estado `PENDIENTE` de reserva | SDD-06 y entidad Reserva lo contemplan | No existe flujo `PENDIENTE`; toda reserva válida nace `CONFIRMADA` | Decisión pendiente de ratificación |
| Duplicado de cliente | `NECESITA ACLARACIÓN` | Correo normalizado o nombre + teléfono normalizados | Decisión pendiente de ratificación |
| Caso límite 16:00 | `NECESITA ACLARACIÓN` | Intervalos semiabiertos `[inicio, fin)` | Decisión confirmada por el usuario según `docs/sprint-2/revision-sdd.md` |
| Política de cancelación | `NECESITA ACLARACIÓN` | Solo se cancela `CONFIRMADA`, conservando historial | Decisión pendiente de ratificación |
| Medios de pago | Pregunta abierta | `EFECTIVO`, `TARJETA`, `TRANSFERENCIA` | Decisión pendiente de ratificación |
| Total de la reserva | Pregunta abierta | `tarifa.precio` del bloque, sin multiplicar por jugadores | Decisión pendiente de ratificación |
| Campo `estado` de Pago | Entidad Pago lo define | Añadido en 2026-11-26 con valores `PAGADO`/`PENDIENTE` | **Corregido tras auditoría** |
| Comprobantes de caja | Responsabilidad del cajero | Comprobante de consulta implementado en 2026-11-26 | **Corregido tras auditoría** |
| Anticipos, retrasos, devoluciones, tarifas por franja y productos | Pendientes o opcionales | No implementados | Pendiente / fuera de alcance |

---

## 9. Definition of Done

Una funcionalidad se considera terminada cuando:
1. Cumple su requisito EARS y sus escenarios Given/When/Then.
2. Guarda y consulta datos correctamente en MySQL.
3. Respeta permisos y validaciones aplicables.
4. Tiene pruebas ejecutadas y resultados documentados.
5. La especificación y la documentación se actualizan si hubo cambios.
