# Matriz de permisos RBAC — BoloAdmin

Fecha: 2026-11-20  
Alcance: siete roles definidos en el plan de trabajo.  
Convención: **E** = escritura/operación, **L** = solo lectura, **—** = denegado, **P** = permiso previsto pero sin endpoint implementado.

---

## 1. Módulos implementados en Sprint 1 + refuerzo RBAC

| Acción / ruta | Admin general | Recepcionista | Cajero | Coordinador | Técnico | Gerente | Cliente |
|---|---|---|---|---|---|---|---|
| `/`, `/privacidad`, `/terminos` (Landing y legales) | Público | Público | Público | Público | Público | Público | Público |
| `/registro` (alta pública de cliente) | Público | Público | Público | Público | Público | Público | Público |
| `/reservas`, `/reservas/{id}/cancelar` | — | — | — | — | — | — | E/L — solo propias |
| `/recepcion/reservas` | L | L | — | — | — | — | — |
| `/dashboard` (panel propio) | E/L — completo | L — recepción | L — caja | L — coordinación | L — técnico | L — indicadores agregados | L — portal cliente |
| `/pistas` — consulta general | L — todas | L — todas | — | L — todas | L — todas | — | L — **solo DISPONIBLE** |
| `/pistas/nueva`, `/pistas/{id}/editar`, `POST /pistas`, `POST /pistas/{id}` | E | — | — | — | — | — | — |
| `POST /pistas/{id}/estado` → `MANTENIMIENTO` | E | — | — | — | E | — | — |
| `POST /pistas/{id}/estado` → `DISPONIBLE`, `OCUPADA`, `RESERVADA`, `FUERA_DE_SERVICIO` | E | — | — | — | **— (bloqueado)** | — | — |
| `/tarifas` — consulta | L — todas (incl. inactivas) | L — **solo activas** | L — **solo activas** | — | — | — | L — **solo activas** |
| `/tarifas/nueva`, `/tarifas/{id}/editar`, `POST /tarifas`, `POST /tarifas/{id}` | E | — | — | — | — | — | — |
| `/usuarios` y formularios de alta/edición | E/L | — | — | — | — | — | — |
| `/mi-perfil` (datos de la sesión) | L | L | L | L | L | L | L |
| Consultar perfil de otro usuario por ID | — | — | — | — | — | — | — |

### Notas sobre la matriz

- **No hay permisos de modificación duplicados.** Solo el administrador general escribe en pistas, tarifas y usuarios. El técnico tiene una única escritura acotada: marcar `MANTENIMIENTO`.
- **Las lecturas compartidas están justificadas:** pistas para recepción/coordinación/técnico por su operación; tarifas activas para recepción/caja/cliente por cobro e información pública.
- **El gerente no consulta listados operativos.** Solo recibe indicadores agregados calculados en el controlador; no tiene acceso a `/pistas`, `/tarifas` ni `/usuarios`.
- **El cliente no puede alterar parámetros de URL** para ver otros datos: `/mi-perfil` usa únicamente `authentication.getName()`.
- **El técnico no puede habilitar pistas.** No se creó una entidad de autorización porque no existe procedimiento definido en la SDD; la vista solo ofrece `MANTENIMIENTO` y el backend rechaza cualquier otro valor con 403.
- **Las filas `Público` no exigen sesión.** Se escribe el texto literal para no confundirlo con `P` (permiso previsto sin endpoint). La Landing y el registro no son pantallas del panel.
- **Reservas es un módulo real, no simulado.** Solo `CLIENTE` puede crear/cancelar y únicamente sus propias reservas; administrador y recepcionista consultan todas desde `/recepcion/reservas`. El panel agregado no permite modificar reservas ajenas.
- **El registro público no deja elegir rol.** `RegistroController` asigna `CLIENTE` y crea el `Cliente` vinculado; un campo `rol` enviado por el navegador sería ignorado.

---

## 2. Módulos del plan de trabajo: estado real después del Sprint 3

| Módulo | Admin | Recepcionista | Cajero | Coordinador | Técnico | Gerente | Cliente | Estado |
|---|---|---|---|---|---|---|---|---|
| Clientes (CRUD) | E/L | E/L | — | — | — | — | L de sí mismo | Implementado: alta, búsqueda, edición y detalle; duplicados por correo o nombre+teléfono. No hay baja lógica. |
| Reservas | E/L | E (crear/modificar/cancelar) | — | — | — | L para reportes | E/L propias | Implementado para cliente y recepción; sin edición por cajero/coordinador/gerente. |
| Turnos | E/L | — | — | E (inicio/fin) | — | — | — | Implementado: `/turnos` con horas reales y estados. |
| Pagos | E/L | — | E/L (registrar abonos, confirmar/marcar pendiente y consultar comprobante) | — | — | — | — | **Implementado en Sprint 3 y corregido en auditoría**: `/pagos/**`. |
| Reportes | E/L | — | — | — | — | L | — | **Implementado en Sprint 3**: `/reportes/**`. |
| Configuración | E | — | — | — | — | — | — | Sin endpoint; no se agregó ningún enlace muerto. |

> No existen permisos ficticios: cada ruta de la tabla tiene controlador, vista y prueba. Lo único que sigue sin implementar es “Configuración”, fuera del alcance acordado.

---

## 3. Defensa aplicada por capa

| Capa | Mecanismo |
|---|---|
| URL / Spring Security | Reglas por método HTTP, con formularios de alta/edición restringidos a administrador antes que las reglas genéricas de consulta. |
| Método / controlador | `@EnableMethodSecurity` + `@PreAuthorize` en todos los controladores de módulos. |
| Lógica de negocio | Validación adicional del estado enviado por el técnico; filtros de `DISPONIBLE` y `activa` en repositorios/consultas; `slot_key` UNIQUE y solapamiento de horarios antes de confirmar; cancelación solo por propietario. |
| Vista / Thymeleaf | `sec:authorize` para menú, panel y acciones; vistas específicas de cliente. Nunca es la única barrera. |
| Datos | Sin ID de usuario en URL; contraseñas BCrypt; usuario inactivo no autentica. |

---

## 4. Rutas Sprint 3 y comprobación HTTP

| Ruta | Método | Admin general | Cajero | Gerente | Otros roles | Defensa |
|---|---|---|---|---|---|---|
| `/pagos` | GET | 200 | 200 | **403** | **403** | `SecurityConfig` + `@PreAuthorize` en `PagoController`. |
| `/pagos/nuevo` | GET | 200 | 200 | **403** | **403** | Igual que arriba. |
| `/pagos` | POST | 200/302 | 200/302 | **403** | **403** | Igual que arriba; CSRF obligatorio. |
| `/pagos/reserva/{id}` | GET | 200 | 200 | **403** | **403** | Igual que arriba. |
| `/pagos/{id}/estado` | POST | 200/302 | 200/302 | **403** | **403** | Confirma (`PAGADO`) o reversa (`PENDIENTE`) un abono; CSRF obligatorio. |
| `/pagos/{id}/comprobante` | GET | 200 | 200 | **403** | **403** | Comprobante de consulta de caja. |
| `/reportes/ingresos` | GET | 200 | **403** | 200 | **403** | `SecurityConfig` + `@PreAuthorize` en `ReporteController`. |
| `/reportes/reservas` | GET | 200 | **403** | 200 | **403** | Igual que arriba. |
| `/reportes/ocupacion` | GET | 200 | **403** | 200 | **403** | Igual que arriba. |
| `/recepcion/reservas/{id}` | GET | 200 | **403** | **403** | 200 solo recepción | El detalle muestra estado de pago; el enlace a `/pagos/reserva/{id}` solo aparece para administrador. |

Resultados reales registrados en `target/smoke-rbac.txt` y en las capturas `11-rbac-403-gerente-pagos.png` y `12-rbac-403-recepcion-pagos.png`:

```text
gerente-pagos=403
cajero-reportes=403
recepcion-pagos=403
cliente-pagos=403
cajero-pagos=200
admin-reportes=200
gerente-reportes=200
```

Además, `RbacAuthorizationTests.panelDiferenciadoPorRol` verifica que el panel de cada rol conserva sus textos propios y no muestra módulos ajenos.
