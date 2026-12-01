# Verificación del Sprint 3 — pagos, reportes y RBAC

Fecha: 2026-11-24  
Entorno: Java 21.0.10, Spring Boot 4.2.0, MySQL 8.0.46, Maven Wrapper.  
Bases: `boloadmin` (desarrollo) y `boloadmin_test` (pruebas automatizadas).  
Aplicación verificada desde `target/BoloAdmin-1.jar` en `http://localhost:8080`.

---

## 1. Comandos ejecutados (salida real)

```powershell
.\mvnw.cmd -B -Dtest=Sprint3Tests test
```
Resultado: **23 pruebas, 0 fallos, 0 errores**.

```powershell
.\mvnw.cmd -B test
```
Resultado: **73 pruebas, 0 fallos, 0 errores, BUILD SUCCESS**.

```powershell
.\mvnw.cmd -B -DskipTests package
```
Resultado: `target/BoloAdmin-1.jar` generado, `BUILD SUCCESS`.

```powershell
java -jar target/BoloAdmin-1.jar
```
Resultado: Tomcat iniciado en el puerto 8080, Hibernate `ddl-auto=validate` contra `schema.sql`, 7 repositorios JPA detectados.

Las salidas crudas de los smoke HTTP se conservan en `target/smoke-*.html`, `target/smoke-rbac.txt` y `target/smoke-pago-tras-reinicio.html`.

---

## 2. Los 15 escenarios obligatorios

| # | Escenario (`Sprint3Tests`) | Resultado real |
|---|---|---|
| 1 | `pagoValidoSeRegistraConFechaAutomatica` | Pago de 20000 guardado con `fechaPago` dentro del instante de la petición, medio `EFECTIVO` y FK a la reserva. **OK**. |
| 2 | `pagoCeroEsRechazado` | `valor=0.00` devuelve `pagos/form`, error en `valor`, mensaje “mayor que cero” y `count()` sin cambios. **OK**. |
| 3 | `pagoNegativoEsRechazado` | `valor=-5000.00` rechazado igual que el caso cero. **OK**. |
| 4 | `pagoAsociadoAReservaExistenteSeConsulta` | Pago de 15000 por `TRANSFERENCIA` consultado en `/pagos/reserva/{id}` con código y detalle. **OK**. |
| 5 | `pagoSinReservaEsRechazado` | Sin `reservaId` y con `reservaId=999999999` se muestran errores; no se guarda nada. **OK**. |
| 6 | `listadoDePagosMuestraRegistros` | `/pagos` devuelve `pagos/list`, incluye el código y la etiqueta `Tarjeta`. **OK**. |
| 7 | `pagosPorReservaMuestranDetalle` | Dos abonos (10000 + 5000) listados; `totalPagado=15000`, estado `Abono parcial`. **OK**. |
| 8 | `saldoPendienteConAbonosParciales` | 20000 + 25000 sobre tarifa de 45000: saldo 25000 → 0; estado `Pagada`; un tercer pago de 1 es rechazado. **OK**. |
| 9 | `ingresosPorFecha` | Filtro por día muestra solo el pago de 18000 y total 18000. **OK**. |
| 10 | `ingresosPorRango` | Pago de hoy (20000) + pago antiguo (15000): hoy = 20000, rango de 5 días = 35000. **OK**. |
| 11 | `reporteReservas` | Reporte por fecha con código, pista, estado `Confirmada`, importe, pagado y saldo. **OK**. |
| 12 | `reporteOcupacion` | Reporte con `Pistas registradas`, `Pistas disponibles`, `Pistas ocupadas`, `Fuera de servicio`, pista y reserva reales. **OK**. |
| 13 | `accesoSinPermisos` | 403 para gerente/recepción/cliente en `/pagos`, cajero en reportes, cliente en reportes; 200 para cajero/admin/gerente en sus rutas. **OK**. |
| 14 | `persistenciaTrasRecargarContexto` | Tras `flush()` + `clear()`, el pago se vuelve a leer desde MySQL con valor, medio y reserva correctos. **OK**. |
| 15 | `sprintsAnterioresSiguenFuncionando` | Dashboard, pistas, tarifas, clientes, recepción, disponibilidad, reservas y turnos responden 200; detalle de reserva muestra el código. **OK**. |

---

## 3. Smoke HTTP con MySQL de desarrollo

Se hizo login real con CSRF y se creó una reserva de demostración desde la interfaz:

| Dato | Valor real |
|---|---|
| Reserva | `RES-7EB28DE80D` (`id_reserva=10`) |
| Cliente | Cliente Demo (`id_cliente=4`, `cliente@boloadmin.test`) |
| Pista / tarifa | `P-01` / `60 minutos` (45000) |
| Fecha y horario | `2027-05-20 10:00–11:00`, 2 jugadores |
| Estado | `CONFIRMADA` |

Después se registraron dos pagos reales por HTTP:

| id_pago | Valor | Medio | Fecha guardada |
|---|---|---|---|
| 1 | 20000.00 | EFECTIVO | `2026-11-24 20:25:52.337410` |
| 2 | 25000.00 | TRANSFERENCIA | `2026-11-24 20:25:52.444339` |

Suma verificada en MySQL: `SELECT COALESCE(SUM(valor),0) FROM pagos WHERE id_reserva=10` → **45000.00**.

Consultas verificadas con HTTP 200 y datos reales:

- `GET /pagos` → lista con `RES-7EB28DE80D` y ambos abonos.
- `GET /pagos/reserva/10` → `Pagada`, total 45000, saldo 0.
- `GET /reportes/ingresos?desde=2026-11-24&hasta=2026-11-24` → total 45000.
- `GET /reportes/reservas?desde=2027-05-20&hasta=2027-05-20` → reserva con código, cliente, pista, horario, estado y saldo.
- `GET /reportes/ocupacion?desde=2027-05-20&hasta=2027-05-20` → pistas y reserva asociada.

---

## 4. Persistencia tras reinicio

Se detuvo el proceso Java, se relanzó `target/BoloAdmin-1.jar` y se volvió a consultar con una sesión nueva:

```text
restart dashboard=200 pagoPage=200 codigo=True pagada=True total45000=True
```

Salvado en `target/smoke-pago-tras-reinicio.html`. Esto confirma que los pagos y el saldo no dependen de la memoria de la aplicación ni del contexto de persistencia.

---

## 5. Control de acceso comprobado por HTTP

Contenido real de `target/smoke-rbac.txt`:

```text
gerente-pagos=403
cajero-reportes=403
recepcion-pagos=403
cliente-pagos=403
cajero-pagos=200
```

También se verificaron sesiones válidas de administrador en `/pagos` y `/reportes/ocupacion`, y de gerente en `/reportes/ingresos`, todas con 200.

---

## 6. Validación del script de despliegue

Se creó una base limpia `boloadmin_clever_validation` y se ejecutó `db/clever-cloud.sql` **dos veces seguidas**:

```text
run1=0 run2=0
```

Tablas creadas: `usuarios`, `clientes`, `pistas`, `tarifas`, `reservas`, `turnos_juego`, `pagos`.  
Datos de demostración tras la segunda ejecución: 7 usuarios, 4 pistas, 4 tarifas, 1 cliente; no se duplicaron filas.  
`SHOW COLUMNS FROM pagos` confirma `valor DECIMAL(12,2)`, `fecha_pago DATETIME(6)`, `medio_pago VARCHAR(30)` y FK a `reservas`.

---

## 7. Correcciones realizadas durante la verificación

1. **Aserción del reporte de ocupación**: el test esperaba `Disponibles`/`Ocupadas`, pero la interfaz muestra `Pistas disponibles`/`Pistas ocupadas`. Se ajustó la aserción al texto real de la vista; el controlador y la vista eran correctos.
2. **Formato de fecha de pago**: las vistas mostraban `2026-11-24T20:25:52...`. Se agregó un mapa `fechasPago` calculado en `PagoController` y `ReporteController` con `yyyy-MM-dd HH:mm`; las capturas se regeneraron.
3. **Robustez de sumas agregadas**: `DashboardController` y `ReporteController` convierten cualquier `Number` a `BigDecimal` mediante `comoDecimal`, evitando depender del tipo concreto devuelto por `COALESCE(SUM(...), 0)`.
4. **Consistencia de scripts**: `db/clever-cloud.sql` ya contenía la tabla `pagos`; se validó su idempotencia real sobre MySQL (sección 6).

---

## 8. Evidencias visuales

Las capturas reales (Chrome headless sobre la aplicación en ejecución) están en [`docs/evidencias/sprint-3`](../evidencias/sprint-3) y se enlazan en el [manual de usuario](../manual-usuario.md):

| Archivo | Contenido |
|---|---|
| `01-login.png` | Pantalla de acceso. |
| `02-dashboard-admin.png` | Panel del administrador con accesos a pagos y reportes. |
| `03-pagos-listado.png` | Listado real de pagos y total del listado. |
| `04-pagos-formulario.png` | Formulario con reserva preseleccionada y saldo. |
| `05-pagos-por-reserva.png` | Estado `Pagada`, total, abonado y saldo de `RES-7EB28DE80D`. |
| `06-reporte-ingresos.png` | Ingresos del día con total real 45000. |
| `07-reporte-reservas.png` | Reporte de reservas con estado y total. |
| `08-reporte-ocupacion.png` | Ocupación por pista y por fecha. |
| `09-dashboard-cajero.png` | Panel del cajero con acciones de cobro y sin reportes. |
| `10-dashboard-gerente.png` | Panel del gerente con accesos de solo lectura a reportes. |
| `11-rbac-403-gerente-pagos.png` | Acceso denegado al gerente en `/pagos`. |
| `12-rbac-403-recepcion-pagos.png` | Acceso denegado a recepción en `/pagos`. |

---

## 9. Conclusión

Sprint 3 queda **completo y verificado**: pagos con abonos y saldo, validaciones, tres reportes con datos reales, RBAC estricto para siete roles, 73/73 pruebas y persistencia comprobada tras reinicio. No quedan botones muertos ni datos ficticios en los reportes: los únicos datos semilla son los usuarios, pistas y tarifas claramente identificados como demostración en `db/data.sql`.

La verificación integral de **todo** el flujo de la página (Landing, registro, cliente, maestros, turnos, pagos, reportes, RBAC y consola del navegador) está documentada en [`docs/evidencias/flujo-completo/verificacion-flujo.md`](../evidencias/flujo-completo/verificacion-flujo.md): **40/40 pasos HTTP** y **19/19 pasos de interfaz**, con un favicon 404 detectado y corregido durante ese recorrido.

La auditoría de 2026-11-26 añadió el estado persistido `PAGADO`/`PENDIENTE`, el comprobante de caja y 8 pruebas nuevas; los detalles están en [`docs/auditoria/correcciones.md`](../auditoria/correcciones.md).
