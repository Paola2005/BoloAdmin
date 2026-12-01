# Verificación final tras las correcciones de auditoría

Fecha: 2026-11-26  
Aplicación: `target/BoloAdmin-1.jar` reconstruido y ejecutado en `http://localhost:8080`.  
Base: `boloadmin` (desarrollo) y `boloadmin_test` (pruebas), MySQL 8.0.46.

---

## 1. Suite automatizada

```powershell
.\mvnw.cmd -B test
```

Resultado real: **73 pruebas, 0 fallos, 0 errores, BUILD SUCCESS**.

- `BoloAdminApplicationTests`: 1/1
- `LandingYReservasTests`: 11/11
- `RbacAuthorizationTests`: 11/11
- `Sprint1AcceptanceTests`: 14/14
- `Sprint2Tests`: 13/13
- `Sprint3Tests`: **23/23** (15 escenarios originales + 8 de auditoría)

---

## 2. Comprobación HTTP en vivo

Con sesión real de cajero y CSRF:

| Paso | Resultado |
|---|---|
| Estado inicial de `RES-7EB28DE80D` | `Pagada` |
| `POST /pagos/1/estado` con `estado=PENDIENTE` | Saldo pasó a `25000` y estado global `Pendiente` |
| `POST /pagos/1/estado` con `estado=PAGADO` | Reserva volvió a `Pagada`, total y pagado `45000` |
| `GET /pagos/1/comprobante` | HTTP 200, contiene `RES-7EB28DE80D` |
| Gerente intenta `POST /pagos/1/estado` | **403** |
| `GET /favicon.svg` sin sesión | **200** |

Verificación en MySQL: pagos `id=1` e `id=2` quedaron en estado `PAGADO` al finalizar la prueba, sin datos inconsistentes.

---

## 3. Esquema

- `pagos.estado VARCHAR(20) NOT NULL DEFAULT 'PAGADO'` con `chk_pagos_estado IN ('PENDIENTE','PAGADO')`.
- `clientes.correo UNIQUE` creado de forma idempotente.
- `db/clever-cloud.sql` ejecutado dos veces sobre base limpia: códigos de salida `0` y `0`.

---

## 4. Documentación actualizada

- `docs/sdd/especificacion-sdd.md` v1.2: NFR-01…07, desviaciones pendientes de ratificación y SDD-13/24 corregidos.
- `docs/rbac/matriz-permisos.md`: rutas `/pagos/{id}/estado` y `/pagos/{id}/comprobante`.
- `docs/manual-usuario.md`: confirmar/reversar abonos y comprobante.
- `docs/documentacion-tecnica.md`: modelo de pagos y endpoints nuevos.
- `docs/matriz-trazabilidad.md`: AUDIT-01…08 y 73 pruebas.
- `docs/requisitos.md`: cumplidos, pendientes y decisiones a ratificar.
- `docs/auditoria/correcciones.md`: relación completa de hallazgos y correcciones.

---

## 5. Estado final

Las correcciones quedan **verificadas por pruebas y por HTTP en vivo**. Siguen pendientes, y así se documenta, los temas sin regla confirmada: estado `PENDIENTE` de reserva, anticipos, retrasos/devoluciones, tarifas por franja, NFR-04/Q14 y configuración general del establecimiento.
