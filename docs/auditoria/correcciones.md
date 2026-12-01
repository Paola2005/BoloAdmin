# Auditoría y correcciones aplicadas

Fecha de la auditoría: 26 de noviembre de 2026  
Fecha de las correcciones: 26 de noviembre de 2026  
Resultado: **73/73 pruebas**, BUILD SUCCESS.

---

## 1. Hallazgo principal

El cajero podía **consultar** si un cliente había pagado, pero **no podía marcar** un abono como `PAGADO` o `PENDIENTE`. El plan de trabajo definía un campo `estado` en la entidad `Pago`, que no existía en el código ni en la base de datos. El estado era calculado en memoria y nadie podía cambiarlo manualmente.

### Corrección

- Nuevo enum `PagoEstado` (`PAGADO`, `PENDIENTE`).
- Columna `estado VARCHAR(20) NOT NULL DEFAULT 'PAGADO'` en `pagos`, con CHECK, en `schema.sql` y `db/clever-cloud.sql`.
- Campo `estado` en `Pago.java`; todo pago nuevo nace `PAGADO`.
- Nuevo endpoint `POST /pagos/{id}/estado`, restringido a `ADMIN_GENERAL` y `CAJERO` por URL y `@PreAuthorize`.
- Solo los abonos `PAGADO` suman al pagado y reducen el saldo.
- Validación: no se puede confirmar un abono si la suma superaría el total de la reserva.
- Botones **Confirmar** y **Pendiente** en el listado y en el detalle de pagos.
- Pruebas AUDIT-01, AUDIT-02 y AUDIT-03.

---

## 2. Otros hallazgos corregidos

| Hallazgo | Corrección |
|---|---|
| Fuga de código y titular de reservas ajenas en `/disponibilidad` | El detalle ahora dice solo “Reserva activa en este intervalo. Franja no disponible.” Prueba AUDIT-06. |
| Botón “Nueva reserva” visible sin filtro de rol | Restringido a ADMIN/RECEPCIÓN; se añadió botón `Reservar` a `/reservas` para CLIENTE. |
| Enlaces de la Landing a `/reservas` visibles para roles no cliente | Protegidos con `sec:authorize="isAnonymous() or hasRole('CLIENTE')"`. |
| `/favicon.svg` no permitido para anónimos | Añadido a `permitAll`. Prueba AUDIT-07. |
| Pagos sobre reservas `FINALIZADA` | Rechazados con mensaje de campo. Prueba AUDIT-04. |
| Reportes con solo `hasta` consultaban un solo día | Ahora incluyen todo el histórico hasta esa fecha. Prueba AUDIT-05. |
| `ocupacion` intercambiaba fechas invertidas | Ahora muestra error y lista vacía, igual que los otros reportes. |
| `actionUrl` perdido en ramas de error de cliente y reserva | Restaurado en ambos controladores. |
| `PerfilController` lanzaba `IllegalStateException` → 500 | Redirige a `/login` con mensaje cuando el usuario ya no existe. |
| Duplicado de cliente solo en aplicación | `clientes.correo` UNIQUE de forma idempotente en ambos scripts SQL. |
| Responsabilidad “genera comprobantes” del cajero sin implementar | Nueva vista `/pagos/{id}/comprobante`, accesible solo a caja/administración. Prueba AUDIT-08. |
| SDD sin tabla NFR | Añadida Tabla 9 (NFR-01…07) en SDD v1.2 §7. |
| Documentación afirmaba “baja lógica” de clientes | Corregido: no existe. |
| Documentación afirmaba “no se implementaron reglas inventadas” | SDD v1.2 §8 registra las desviaciones pendientes de ratificación. |

---

## 3. Pruebas añadidas

`Sprint3Tests` pasó de 15 a 23 pruebas:

1. `cajeroMarcaAbonoComoPendienteYConfirma`
2. `soloCajeroYAdminCambianEstadoDelAbono`
3. `confirmarAbonoQueSuperaTotalEsRechazado`
4. `pagoSobreReservaFinalizadaEsRechazado`
5. `reporteConSoloHastaIncluyeHistorial`
6. `disponibilidadNoExponeDatosAjenos`
7. `faviconSvgEsPublico`
8. `comprobanteSoloParaCajaYAdministracion`

Suite completa: **73 pruebas, 0 fallos, 0 errores**.

---

## 4. Lo que sigue pendiente

No se implementó nada que no tuviera una regla mínima documentada o que hubiera quedado fuera de alcance:

- Estado `PENDIENTE` de reserva, decisión de duplicado, cancelación, medios de pago y total de reserva: **pendientes de ratificación** (SDD v1.2 §8).
- Anticipos, tarifas por franja horaria, retrasos, devoluciones y productos de consumo: **pendientes o fuera de alcance**.
- NFR-04 y Q14: **sin umbrales medibles**.
- Configuración general del establecimiento: **sin endpoint**.

No se marcaron como terminados elementos que no fueron verificados.

La verificación final en vivo está en [`verificacion-final.md`](verificacion-final.md).
