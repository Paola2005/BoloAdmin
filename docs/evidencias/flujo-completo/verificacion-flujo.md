# Verificación integral del flujo de la página

Fecha: 2026-11-24  
Aplicación: `target/BoloAdmin-1.jar` (reconstruido después del último cambio).  
Entorno: Java 21, MySQL 8.0.46, Chrome headless para la verificación de interfaz.  
Método: dos recorridos reales sobre la aplicación en ejecución, sin mocks ni datos inventados en los reportes.

> Nota: este recorrido se ejecutó antes de la auditoría de 2026-11-26. La funcionalidad de marcar abonos `PAGADO`/`PENDIENTE`, el comprobante y los ajustes de permisos se verificaron después en [`docs/auditoria/correcciones.md`](../../auditoria/correcciones.md) con 73/73 pruebas.

---

## 1. Resultados globales

| Verificación | Resultado |
|---|---|
| Recorrido HTTP de extremo a extremo (registro, login, reservas, maestros, turnos, pagos, reportes y RBAC) | **40 PASS / 0 FAIL** |
| Recorrido de interfaz en navegador (Landing → CTA → login → todos los menús del panel) | **19 PASS / 0 FAIL**, sin errores de consola JS |
| Suite automatizada completa tras el último cambio | **65/65**, `BUILD SUCCESS` |

Salidas crudas:

- [`verificacion-flujo.txt`](verificacion-flujo.txt)
- [`verificacion-ui.txt`](verificacion-ui.txt)
- Scripts reproducibles: [`verificar-flujo.ps1`](verificar-flujo.ps1) y [`verificar-ui.js`](verificar-ui.js).

---

## 2. Cómo reproducirlo

Con la aplicación corriendo en `http://localhost:8080`:

```powershell
& 'docs\evidencias\flujo-completo\verificar-flujo.ps1'
```

El script usa `C:\mysql\bin\mysql.exe` y las credenciales de desarrollo `boloadmin/boloadmin` solo para leer los IDs generados. Escribe `verificacion-flujo.txt` en UTF-8.

Para el recorrido visual se usa `playwright-core` y Chrome instalado:

```powershell
npm install --prefix $env:TEMP\opencode\bolo-playwright playwright-core
node 'docs\evidencias\flujo-completo\verificar-ui.js'
```

El script de UI usa la ruta `C:/Program Files/Google/Chrome/Application/chrome.exe`; si Chrome está en otra ruta, ajustar la constante `CHROME`.

---

## 3. Flujo HTTP verificado (40 pasos)

### 3.1 Público y cliente

1. La Landing carga y contiene **RESERVAR AHORA**.
2. `/registro` muestra el formulario y rechaza correo/clave inválidos.
3. El registro público crea una cuenta `CLIENTE` y redirige a `/login?registro`.
4. Al entrar desde **RESERVAR AHORA**, Spring Security conserva la URL y lleva a `/reservas` tras el login.
5. El portal del cliente y el formulario de reserva cargan.
6. El cliente crea una reserva, la ve en su historial y la cancela; el historial conserva el registro con estado `CANCELADA`.

### 3.2 Administrador y recepción

7. El administrador entra al panel y crea una pista, una tarifa y un cliente nuevos, verificados en sus listados.
8. `/recepcion/reservas/nueva` crea una reserva con cliente real, pista, tarifa y jugadores.
9. El detalle de la reserva muestra **Estado de pago** y el botón **Ver pagos y saldo** solo para administrador.
10. `/usuarios` responde correctamente.

### 3.3 Coordinador

11. `/turnos` carga.
12. Se inicia un turno sobre la reserva confirmada; se consulta el `id_turno` en MySQL.
13. Se finaliza el turno y se comprueba el estado `FINALIZADO` en la base.

### 3.4 Cajero

14. `/pagos` carga.
15. Un pago con valor `0.00` es rechazado en la interfaz con el mensaje “mayor que cero”.
16. Se registran dos abonos reales (`20000` y `25000`) sobre la reserva de 45000.
17. La consulta por reserva muestra ambos abonos y el estado `Pagada`.

### 3.5 Gerente y RBAC

18. Los tres reportes (`ingresos`, `reservas`, `ocupacion`) cargan para gerente.
19. Un rango invertido de fechas muestra el error correspondiente.
20. Se confirman los 403 esperados: gerente→`/pagos`, cajero→reportes, recepción→`/pagos`, cliente→`/pagos`.
21. Se confirman los 200 permitidos: cajero→`/pagos`, administrador→reportes.
22. La Landing sigue disponible al final del recorrido.

---

## 4. Flujo visual verificado (19 pasos)

El navegador realizó este recorrido:

1. Cargar `/` y comprobar el CTA.
2. Pulsar **RESERVAR AHORA** → `/login`.
3. Autenticar como administrador.
4. Confirmar el `403` esperado en `/reservas?continue` (el portal cliente no es del administrador).
5. Abrir `/dashboard`.
6. Recorrer todos los enlaces del menú disponibles para administrador: `/dashboard`, `/pistas`, `/tarifas`, `/clientes`, `/recepcion/reservas`, `/disponibilidad`, `/turnos`, `/pagos`, `/reportes/ingresos`, `/reportes/reservas`, `/reportes/ocupacion`, `/usuarios` y `/mi-perfil`.
7. Verificar que no hay errores de consola JavaScript.

Cada página renderizó su contenido y la URL final coincidió con la ruta pulsada. El enlace `/reservas` no aparece para administrador por RBAC; se verificó por HTTP con la cuenta de cliente.

---

## 5. Datos generados en la última ejecución

| Dato | Valor |
|---|---|
| Cliente QA registrado públicamente | `flujo.qa.20261124205644@boloadmin.test` |
| Reserva del cliente | `RES-E9E5A9A3D0` (creada y cancelada) |
| Pista QA | `P-QA-20261124205644` |
| Tarifa QA | `Tarifa QA 20261124205644` |
| Reserva de recepción | `RES-B6D2B47624` (usada para turno y pagos) |
| Turno | `id=5`, estado final `FINALIZADO` |
| Pagos | `20000 EFECTIVO` + `25000 TRANSFERENCIA` = `45000` |

Son datos de prueba identificados con el sufijo `20261124205644`; no se usan en los documentos ni en las capturas del manual, donde se conserva la reserva demo original `RES-7EB28DE80D`.

---

## 6. Hallazgo corregido durante la verificación

Al recorrer la Landing en navegador se detectó un **404 en `/favicon.ico`** que generaba un error en la consola del navegador (no afectaba funcionalidad, pero sí limpieza de la UI).

Corrección aplicada:

- Se creó `src/main/resources/static/favicon.svg` con la identidad visual neón.
- Se añadió `<link rel="icon" type="image/svg+xml" href="/favicon.svg" />` en `layouts/main.html`, `landing/index.html`, `login.html`, `registro.html`, `informacion/privacidad.html`, `informacion/terminos.html` y `error.html`.
- Se reconstruyó el JAR, se reinició la aplicación y se repitió el recorrido visual: `favicon=200` y **0 errores de consola**.

Después del cambio se volvió a ejecutar la suite completa: **65/65**.

---

## 7. Conclusión

El flujo completo de la página quedó verificado en dos niveles complementarios:

- **Funcional:** 40 pasos HTTP con formularios reales, base de datos MySQL y control de permisos.
- **Visual:** 19 pasos en navegador con recorrido de menús y consola limpia.

No se encontraron botones muertos, rutas que no renderizan, errores de JavaScript ni accesos indebidos. El único problema detectado (favicon 404) fue corregido y reverificado.
