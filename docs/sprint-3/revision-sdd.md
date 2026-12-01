# Revisión SDD previa al Sprint 3

Fecha: 2026-11-24  
Regla aplicada: antes de programar cada funcionalidad se revisó su requisito EARS y sus criterios Given/When/Then en `docs/sdd/especificacion-sdd.md`. Ninguna regla de negocio se inventó: las preguntas abiertas que afectaban a pagos y reportes se resolvieron y quedaron registradas.

---

## 1. Requisitos revisados

| Requisito | Decisión aplicada antes de codificar |
|---|---|
| SDD-13 | El pago guarda `valor`, `fechaPago` automática y `medioPago`; la reserva debe existir y no estar cancelada. |
| SDD-14 | Valor `> 0`; además se rechaza sobrepago del saldo y pago sobre reserva ya pagada. |
| SDD-15 | Ingresos se filtran por `fechaPago`; el total es la suma real de los pagos incluidos. Sin filtros se muestra el histórico. |
| SDD-16 | Reporte de reservas por `fecha_reserva`; muestra código, cliente, pista, horario, estado, total, pagado y saldo. |
| SDD-17 | `/pagos/**` restringido a ADMIN_GENERAL y CAJERO; `/reportes/**` a ADMIN_GENERAL y GERENTE. |
| SDD-18 | Errores de formulario mostrados junto al campo y en un aviso general, con el mismo lenguaje visual del panel. |
| SDD-19 | Persistencia verificada con `flush()`/`clear()` en pruebas y con reinicio real del JAR. |
| SDD-20 | Consultas JPQL con parámetros nombrados y métodos derivados de Spring Data JPA. |
| SDD-24 | Saldo = `total de la tarifa − suma de pagos`, nunca negativo; estados `Pendiente`, `Abono parcial`, `Pagada`. |

---

## 2. Preguntas cerradas durante el sprint

| Pregunta | Resolución | Fuente |
|---|---|---|
| Q9 — valor total de la reserva | `tarifa.precio` del bloque; no se multiplica por jugadores. | Criterio confirmado y aplicado en `PagoController`, `ReporteController`, `DashboardController` y `RecepcionReservasController`. |
| Q10 — medios de pago | `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, con etiquetas en español. | Enum `MedioPago` y CHECK en `pagos.medio_pago`. |
| Q2 — MANTENIMIENTO vs FUERA_DE_SERVICIO | Ambos bloquean reservas; solo `DISPONIBLE` es reservable. | Sprint 2, confirmado en el reporte de ocupación. |
| Q4/Q8 — estados de reserva/solicitud | No hay `PENDIENTE`; alta válida queda `CONFIRMADA`. | Sprint 2. |
| Q5 — límite horario | Intervalos semiabiertos `[inicio, fin)`. | Sprint 2. |
| Q6 — cancelación | Solo `CONFIRMADA`; se conserva historial y se libera `slot_key`. | Sprint 2. |

Las preguntas Q12, Q13 y Q14 permanecen fuera de alcance o pendientes de criterios medibles; no se implementaron reglas inventadas.

---

## 3. Criterios Given/When/Then ejecutados

Los 15 escenarios de `Sprint3Tests` corresponden uno a uno a los criterios de aceptación de SDD-13 a SDD-16, SDD-18 a SDD-20 y SDD-24, más la regresión de los sprints anteriores. Los resultados reales están en [`verificacion.md`](verificacion.md).

Ejemplo representativo (SDD-24):

```text
Given una reserva de 45000 con un abono de 20000.
When se consulta /pagos/reserva/10.
Then se muestran total 45000, pagado 20000, saldo 25000 y estado "Abono parcial".

Given un segundo abono de 25000.
When se consulta de nuevo la reserva.
Then el saldo es 0, el estado es "Pagada" y un tercer pago es rechazado.
```

---

## 4. Impacto en la documentación

- `docs/sdd/especificacion-sdd.md` quedó en versión 1.1 con los estados reales de SDD-01…24 y las decisiones Q1…Q14.
- `docs/rbac/matriz-permisos.md` incorpora las rutas `/pagos/**` y `/reportes/**` y las respuestas HTTP verificadas.
- Este documento sirve de registro de la revisión previa; el manual de usuario y la documentación técnica enlazan las evidencias reales.
