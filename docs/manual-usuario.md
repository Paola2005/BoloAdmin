# Manual de usuario — BoloAdmin

Versión: 1.1 (Sprint 3)  
Fecha: 2026-11-24  
Público: administrador general, recepcionista, cajero, coordinador, técnico, gerente y cliente.

---

## 1. Acceso

1. Abra `http://localhost:8080`.
2. En la Landing pública puede consultar pistas y tarifas reales y pulsar **RESERVAR AHORA**.
3. Para entrar al panel, abra `/login` y escriba correo y clave de demostración:

| Rol | Correo | Clave |
|---|---|---|
| Administrador general | `admin@boloadmin.test` | `admin123` |
| Recepcionista | `recepcion@boloadmin.test` | `recep123` |
| Cajero | `cajero@boloadmin.test` | `caja123` |
| Coordinador | `coordinador@boloadmin.test` | `coord123` |
| Técnico | `tecnico@boloadmin.test` | `tec123` |
| Gerente | `gerente@boloadmin.test` | `gerente123` |
| Cliente | `cliente@boloadmin.test` | `cliente123` |

![Pantalla de login](evidencias/sprint-3/01-login.png)

Tras iniciar sesión, el menú lateral muestra únicamente los módulos autorizados para el rol. Si intenta abrir una ruta ajena, el sistema responde `403` y muestra la página de acceso denegado.

---

## 2. Panel según el rol

- **Administrador general**: control total; ve usuarios, pistas, tarifas, reservas, pagos y los tres reportes.
- **Cajero**: registra y consulta pagos; ve tarifas activas para saber cuánto cobrar; no ve reportes ni puede editar reservas.
- **Gerente**: ve indicadores agregados y los reportes de ingresos, reservas y ocupación; no ve pagos ni listados operativos.
- **Recepcionista**: gestiona clientes y reservas; ve el estado de pago en el detalle, pero no puede cobrar ni consultar reportes.
- **Coordinador / técnico**: gestionan pistas y turnos según sus permisos; no ven pagos ni reportes.
- **Cliente**: portal propio con `/reservas` y `/mi-perfil`; solo ve sus reservas.

![Panel del administrador](evidencias/sprint-3/02-dashboard-admin.png)

![Panel del cajero](evidencias/sprint-3/09-dashboard-cajero.png)

![Panel del gerente](evidencias/sprint-3/10-dashboard-gerente.png)

---

## 3. Registrar un pago (administrador o cajero)

1. En el menú lateral pulse **Pagos**.
2. Pulse **Registrar pago**.
3. En **Reserva**, seleccione una reserva existente por código, cliente, fecha y hora.
4. Escriba el **Valor** del cobro o abono. Debe ser mayor que cero y no superar el saldo pendiente.
5. Seleccione el **Medio de pago**: Efectivo, Tarjeta o Transferencia.
6. Pulse **Guardar pago**. La fecha y hora se registran automáticamente.

Si falta la reserva, el valor es cero/negativo, la reserva está cancelada, ya está pagada o el valor supera el saldo, el formulario permanece abierto, marca el campo y muestra un mensaje claro. No se guarda ningún pago inválido.

### Consultar pagos

- En `/pagos` puede buscar por código de reserva (`RES-...`) y ver valor, medio, fecha, estado, cliente y pista de cada cobro.
- En `/pagos/reserva/{id}` o pulsando el ojo en el listado ve el detalle de una reserva: total de la tarifa, total abonado, saldo pendiente, estado de pago y todos sus abonos.

### Confirmar o reversar un abono

El cajero y el administrador general pueden, en el listado o en el detalle de la reserva:

- Pulsar **Confirmar** para marcar un abono como **PAGADO**. Solo los abonos pagados reducen el saldo.
- Pulsar **Pendiente** para marcar un abono como **PENDIENTE**. Ese abono deja de sumarse al pagado y el saldo aumenta.
- El sistema rechaza la confirmación si la suma resultante superaría el total de la reserva.

El recepcionista, el gerente, el coordinador, el técnico y el cliente ven el estado, pero **no pueden cambiarlo**.

### Comprobante

En cada abono hay un botón con icono de recibo que abre `/pagos/{id}/comprobante`. Muestra reserva, cliente, pista, fecha, medio, valor y estado, y permite imprimirlo. Es una consulta de caja interna, no una factura electrónica.

![Formulario de pago](evidencias/sprint-3/04-pagos-formulario.png)

![Listado de pagos](evidencias/sprint-3/03-pagos-listado.png)

### Ejemplo real de demostración

La reserva `RES-7EB28DE80D` (Cliente Demo, `P-01`, `2027-05-20 10:00–11:00`, tarifa de 45000) recibió dos abonos reales: 20000 en efectivo y 25000 por transferencia. El sistema muestra **Pagada**, total 45000 y saldo 0.

![Pagos por reserva](evidencias/sprint-3/05-pagos-por-reserva.png)

---

## 4. Estado de pago desde una reserva

En **Recepción → Reservas**, abra el detalle de una reserva. El bloque de datos muestra el **Estado de pago** y el saldo calculado. Si la sesión es de administrador general, aparece además el botón **Ver pagos y saldo** que lleva a `/pagos/reserva/{id}`. El recepcionista ve el estado, pero no el botón de cobro.

---

## 5. Reportes (administrador o gerente)

En el menú **Análisis** hay tres accesos reales.

### 5.1 Ingresos

1. Abra **Ingresos**.
2. Opcionalmente escriba **Desde** y **Hasta** y pulse **Filtrar**.
3. El sistema muestra cada pago (fecha legible, reserva, cliente, pista, medio y valor) y el **total del periodo** calculado con los pagos guardados.
4. **Limpiar** muestra todo el histórico. Si la fecha inicial es posterior a la final, se muestra un error y no se calcula un total engañoso.

![Reporte de ingresos](evidencias/sprint-3/06-reporte-ingresos.png)

### 5.2 Reporte de reservas

Muestra código, cliente, pista, fecha, horario, estado, total, pagado, saldo y estado de pago. Sin filtros consulta todo el histórico; con filtros respeta el rango de `fecha_reserva`.

![Reporte de reservas](evidencias/sprint-3/07-reporte-reservas.png)

### 5.3 Ocupación

Muestra:

- Pistas registradas, disponibles, ocupadas/reservadas, fuera de servicio y en mantenimiento.
- Un resumen de reservas por pista.
- Una tabla agrupada por pista y fecha con confirmadas, en curso, finalizadas y canceladas.
- El detalle de cada reserva del periodo.

Sin filtros consulta el día actual.

![Reporte de ocupación](evidencias/sprint-3/08-reporte-ocupacion.png)

---

## 6. Permisos y accesos denegados

Los accesos están protegidos en el servidor, no solo ocultos en el menú:

- Un gerente que escriba `/pagos` recibe **403**.
- Un cajero que escriba `/reportes/ingresos` recibe **403**.
- Un recepcionista o cliente que escriba `/pagos` recibe **403**.

![403 para gerente en pagos](evidencias/sprint-3/11-rbac-403-gerente-pagos.png)

![403 para recepción en pagos](evidencias/sprint-3/12-rbac-403-recepcion-pagos.png)

---

## 7. Módulos heredados de los sprints 1 y 2

El manual de los módulos anteriores se mantiene en `docs/sprint-1/verificacion.md` y `docs/sprint-2/verificacion.md`. Siguen operativos:

- Landing y registro público.
- Alta/edición de pistas, tarifas, usuarios y clientes.
- Alta, edición, cancelación y consulta de reservas con control de cruces.
- Disponibilidad por fecha y franja.
- Inicio y finalización de turnos.
- Portal del cliente.

Sprint 3 se integró sin sustituir ni romper estos flujos: la suite completa pasa 65/65.

---

## 8. Datos de demostración

Los usuarios, pistas, tarifas y el cliente demo están marcados como ficticios en `db/data.sql`. Los pagos de evidencia **no** se siembran en el SQL: se crearon con peticiones HTTP reales y persisten en MySQL. Pueden eliminarse desde la base de desarrollo si se desea una instalación limpia; el sistema seguirá funcional porque ningún reporte depende de datos inventados.
