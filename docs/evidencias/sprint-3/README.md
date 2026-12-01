# Evidencias visuales del Sprint 3

Capturas reales tomadas con Chrome headless sobre la aplicación en ejecución (`target/BoloAdmin-1.jar`, `http://localhost:8080`) el 2026-11-24. No son maquetas: muestran los pagos y reservas persistidos en MySQL de desarrollo.

| Archivo | Descripción |
|---|---|
| `01-login.png` | Formulario de acceso. |
| `02-dashboard-admin.png` | Panel del administrador con accesos a pagos, ingresos, reservas y ocupación. |
| `03-pagos-listado.png` | Listado de los dos pagos de `RES-7EB28DE80D` y total del listado. |
| `04-pagos-formulario.png` | Formulario de pago con reserva preseleccionada y saldo real. |
| `05-pagos-por-reserva.png` | Reserva `RES-7EB28DE80D`: total 45000, abonado 45000, saldo 0, estado Pagada. |
| `06-reporte-ingresos.png` | Reporte de ingresos del día con total real 45000. |
| `07-reporte-reservas.png` | Reporte de reservas del 2027-05-20 con estado y total. |
| `08-reporte-ocupacion.png` | Ocupación de pistas y reservas asociadas. |
| `09-dashboard-cajero.png` | Panel del cajero con registro/consulta de pagos y sin reportes. |
| `10-dashboard-gerente.png` | Panel del gerente con accesos de solo lectura a los tres reportes. |
| `11-rbac-403-gerente-pagos.png` | Página 403 al intentar abrir `/pagos` como gerente. |
| `12-rbac-403-recepcion-pagos.png` | Página 403 al intentar abrir `/pagos` como recepcionista. |

Inscripción en el manual: [`docs/manual-usuario.md`](../../manual-usuario.md).  
Detalle de los datos y resultados: [`docs/sprint-3/verificacion.md`](../sprint-3/verificacion.md).
