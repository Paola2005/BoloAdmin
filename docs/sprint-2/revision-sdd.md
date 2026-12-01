# Sprint 2 — Revisión SDD y decisiones de negocio

Fuente: `docs/sdd/especificacion-sdd.md` (SDD-05 … SDD-12, reglas confirmadas y preguntas Q2 … Q6).

Este documento cierra las dudas que el SDD marcaba como `[NECESITA ACLARACIÓN]` antes de programar. Las decisiones usan las reglas entregadas para el Sprint 2 y no introducen módulos de pagos ni reportes.

---

## 1. Decisiones que cierran preguntas abiertas

| # | Decisión adoptada | Requisitos afectados | Justificación |
|---|-------------------|----------------------|---------------|
| Q2 | `MANTENIMIENTO` y `FUERA_DE_SERVICIO` son estados operativos distintos, pero **ambos bloquean reservas y no aparecen como disponibles**. Solo `DISPONIBLE` permite reservar. `OCUPADA`/`RESERVADA` reflejan ocupación activa (reserva confirmada o turno en curso). | SDD-03, SDD-08, SDD-21 | Se mantiene la distinción del plan: el técnico marca `MANTENIMIENTO`; `FUERA_DE_SERVICIO` lo gestiona administración. Para la disponibilidad ambos son “no reservables”, que es lo que pide SDD-08. |
| Q3 | Duplicado de cliente: con correo, otro cliente con el **mismo correo normalizado** (trim + minúsculas); sin correo, otro cliente con el **mismo nombre y teléfono normalizados**. La edición excluye el propio registro. | SDD-05 | El correo ya es el identificador único usado por el registro público; el teléfono es obligatorio en el alta de recepción y permite distinguir homónimos cuando no hay correo. |
| Q4 | No existe flujo `PENDIENTE` en esta versión. Toda reserva creada (portal del cliente o recepción) se guarda como **`CONFIRMADA`** porque la disponibilidad se valida antes de guardar. | SDD-06, SDD-23 | El SDD permite `PENDIENTE` **o** `CONFIRMADA` “según el flujo definido”. No hay aprobación posterior implementada ni se inventa una bandeja de solicitudes. |
| Q5 | Intervalos **semiabiertos** `[inicio, fin)`. Se rechaza `15:30–16:30` frente a `15:00–16:00`; se permite `16:00–17:00` frente a `15:00–16:00`. Regla: `nuevoInicio < existenteFin && nuevoFin > existenteInicio`. | SDD-07 | Caso límite confirmado por el usuario: reservas consecutivas son válidas. |
| Q6 | Solo se puede cancelar una reserva en estado `CONFIRMADA` (es decir, que aún no inició turno). Al cancelar: `estado=CANCELADA`, `slotKey=null`, historial conservado y franja libre. No hay devoluciones ni pagos en este sprint. | SDD-10 | El usuario pidió “cambiar el estado y liberar la franja”. Cancelar un turno ya iniciado dejaría el turno inconsistente, por eso se exige finalizarlo primero. |

---

## 2. Reglas operativas adoptadas para el Sprint 2

1. **Estados de reserva**: `CONFIRMADA`, `EN_CURSO`, `CANCELADA`, `FINALIZADA`.
   - `EN_CURSO` = tiene un turno iniciado.
   - `FINALIZADA` = el turno terminó; se conserva en historial y ya no bloquea la pista.
   - "Vigente" para modificar = `CONFIRMADA`. Las reservas `EN_CURSO`, `CANCELADA` y `FINALIZADA` no se editan.
2. **Estados de turno**: `EN_CURSO`, `FINALIZADO`. Un turno por reserva (relación 1:1).
3. **Inicio de turno**: requiere reserva `CONFIRMADA`, pista `DISPONIBLE` y ausencia de turno previo. Registra `horaInicioReal` con `LocalDateTime.now()`, pone reserva `EN_CURSO` y pista `OCUPADA`.
4. **Fin de turno**: requiere turno `EN_CURSO`. Registra `horaFinReal`, pone turno `FINALIZADO`, reserva `FINALIZADA`, libera `slotKey` y devuelve la pista a `DISPONIBLE`.
5. **Código de reserva**: se genera automáticamente con prefijo `RES-` y 10 caracteres hexadecimales en mayúscula. Se comprueba unicidad en el repositorio y se refuerza con índice `UNIQUE` en MySQL. Las filas históricas se retrorellenan con `RES-` + id.
6. **Jugadores**: entero entre 1 y la capacidad de la pista. El portal del cliente reserva para 1 jugador; recepción puede registrar la cantidad real.
7. **Hora de fin**:
   - Portal del cliente: se calcula desde la duración de la tarifa (comportamiento ya verificado en Sprint 1).
   - Recepción: se indica explícitamente en el formulario; debe ser posterior a la hora de inicio y no cruzar la medianoche.
8. **Disponibilidad**: se consulta por fecha + intervalo. Una pista se muestra como disponible solo si su estado es `DISPONIBLE` y no tiene reserva activa (`CONFIRMADA`/`EN_CURSO`) que se solape. Las demás se muestran con el motivo: estado operativo u horario ocupado.
9. **Perfiles**: recepción/admin gestionan clientes y reservas; coordinador/admin gestionan turnos. Cliente mantiene su portal de solo lectura + reserva/cancelación propias, sin acceso a paneles internos.

---

## 3. Trazabilidad SDD-05 … SDD-12

| Requisito | Criterio Given/When/Then | Implementación prevista en el Sprint 2 |
|-----------|--------------------------|-----------------------------------------|
| SDD-05 | Cliente válido → aparece en listado; duplicado → rechazo; vacíos → errores. | `ClienteForm`, `ClienteController`, `clientes/list.html`, `clientes/form.html`, `clientes/detalle.html`, `ClienteRepository`. |
| SDD-06 | Reserva válida → código único guardado. | `ReservaAdminForm`, alta en `RecepcionReservasController`, `codigo` único en `Reserva`. |
| SDD-07 | Solape rechazado; consecutiva aceptada; crear y modificar validan. | `ReservaRepository.findSolapes(...)` con intervalos semiabiertos, reutilizada por portal y recepción. |
| SDD-08 | Consulta por fecha/franja; ocupadas y fuera de servicio se distinguen. | `DisponibilidadController`, `DisponibilidadFila`, `reservas/disponibilidad.html`. |
| SDD-09 | Reserva vigente → modificación si franja libre; ocupada → sin cambios. | GET/POST `/recepcion/reservas/{id}/editar` con validación excluyendo la propia reserva. |
| SDD-10 | Cancelación cambia estado y libera franja. | POST `/recepcion/reservas/{id}/cancelar` y portal del cliente, ambos con `slotKey=null`. |
| SDD-11 | Reserva confirmada → turno `EN_CURSO` con hora real. | `TurnoJuego`, `TurnoEstado`, `TurnoController`, `turnos/list.html`. |
| SDD-12 | Turno en curso → `FINALIZADO` con hora real y pista disponible. | POST `/turnos/{id}/finalizar`. |

---

## 4. Alcance explícitamente excluido

- No se crean entidades ni rutas de `Pago`, `ProductoConsumo`, saldos ni reportes (SDD-13 a SDD-16 y SDD-24 quedan para Sprint 3).
- No se usa `PENDIENTE` ni bandeja de aprobación de solicitudes del cliente.
- No se modifica el RBAC del Sprint 1; solo se amplían reglas para las rutas nuevas de Sprint 2.
