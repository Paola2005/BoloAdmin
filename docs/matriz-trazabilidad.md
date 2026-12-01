# Matriz de trazabilidad — BoloAdmin

Fecha: 2026-11-26  
Alcance: SDD-01 … SDD-24, NFR-01…07, Sprint 1, Sprint 2, Sprint 3 y correcciones de auditoría.  
Leyenda: **OK** = implementado, probado y evidenciado; **FUERA** = excluido del alcance; **PEND** = pendiente de criterios del documento base.

| ID | Requisito / historia | Código principal | Prueba ejecutada | Evidencia | Estado |
|---|---|---|---|---|---|
| SDD-01 | Inicio de sesión y menú por rol | `AuthController`, `SecurityConfig`, `login.html` | `BoloAdminApplicationTests`, `RbacAuthorizationTests` | Captura `01-login.png` | OK |
| SDD-02 | Gestión de pistas | `Pista`, `PistaController`, `pistas/*` | `Sprint1AcceptanceTests` | `docs/sprint-1/verificacion.md` | OK |
| SDD-03 | Pistas no disponibles bloquean reservas | `ReservaController`, `PistaEstado`, `slot_key` | `Sprint2Tests`, `LandingYReservasTests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-04 | Tarifas disponibles al reservar | `Tarifa`, `TarifaController`, `ReservaController` | `Sprint1AcceptanceTests`, `Sprint2Tests` | `docs/sprint-1/verificacion.md` | OK |
| SDD-05 | Duplicado de cliente | `ClienteController`, `ClienteRepository` | `Sprint2Tests` (SPRINT2-01/02/03) | `docs/sprint-2/verificacion.md` | OK |
| SDD-06 | Alta de reserva con código único | `ReservaRepository.generarCodigoUnico`, `RecepcionReservasController` | `Sprint2Tests`, `Sprint3Tests` (regresión) | Captura `07-reporte-reservas.png` | OK |
| SDD-07 | Control de cruces | `ReservaRepository`, `slot_key` UNIQUE | `Sprint2Tests` | `docs/sprint-2/revision-sdd.md` | OK |
| SDD-08 | Consulta de disponibilidad | `PistaController`, `reservas/disponibilidad.html` | `LandingYReservasTests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-09 | Modificación de reserva | `RecepcionReservasController` | `Sprint2Tests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-10 | Cancelación con historial | `RecepcionReservasController`, `ReservaController` | `Sprint2Tests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-11 | Iniciar turno | `TurnoController`, `TurnoJuego` | `Sprint2Tests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-12 | Finalizar turno | `TurnoController`, `TurnoJuego` | `Sprint2Tests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-13 | Registrar pago | `Pago`, `PagoForm`, `PagoRepository`, `PagoController`, `pagos/form.html` | `Sprint3Tests.pagoValidoSeRegistraConFechaAutomatica` | Captura `04-pagos-formulario.png` | OK |
| SDD-14 | Validar pago | Validación Bean + `BindingResult` en `PagoController` | `pagoCeroEsRechazado`, `pagoNegativoEsRechazado`, `pagoSinReservaEsRechazado`, `saldoPendienteConAbonosParciales` | `docs/sprint-3/verificacion.md` §2 | OK |
| SDD-15 | Ingresos por fecha/rango | `ReporteController.ingresos`, `PagoRepository.findEntre/totalEntre`, `reportes/ingresos.html` | `ingresosPorFecha`, `ingresosPorRango` | Captura `06-reporte-ingresos.png` | OK |
| SDD-16 | Reporte de reservas | `ReporteController.reservas`, `ReporteReservaFila`, `reportes/reservas.html` | `reporteReservas` | Captura `07-reporte-reservas.png` | OK |
| SDD-17 | RBAC siete roles | `SecurityConfig`, `@PreAuthorize`, `sec:authorize` | `RbacAuthorizationTests`, `Sprint3Tests.accesoSinPermisos` | Capturas 11 y 12, `smoke-rbac.txt` | OK |
| SDD-18 | Validación de formularios | `@Valid`, `BindingResult`, mensajes en vistas | Todas las suites | Formulario de pagos, captura 04 | OK |
| SDD-19 | Persistencia | `schema.sql`, entidades JPA, repositorios | `Sprint3Tests.persistenciaTrasRecargarContexto` | `smoke-pago-tras-reinicio.html` | OK |
| SDD-20 | Consultas seguras | Repositorios parametrizados, sin SQL dinámico | Revisión de código + suites | `docs/documentacion-tecnica.md` §4 | OK |
| SDD-21 | Cambio de estado de pista | `PistaController`, `PistaEstado` | `RbacAuthorizationTests`, `Sprint1AcceptanceTests` | `docs/rbac/matriz-permisos.md` | OK |
| SDD-22 | Portal del cliente consulta propias reservas | `ReservaController`, `PerfilController` | `LandingYReservasTests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-23 | Cliente solicita reserva | `ReservaController` | `LandingYReservasTests` | `docs/sprint-2/verificacion.md` | OK |
| SDD-24 | Saldo y pagos pendientes | `PagoController.porReserva`, `DashboardController`, `RecepcionReservasController`, `pagos/reserva.html` | `pagosPorReservaMuestranDetalle`, `saldoPendienteConAbonosParciales` | Captura `05-pagos-por-reserva.png` | OK |
| Ocupación (sin ID SDD propio) | Reporte de ocupación | `ReporteController.ocupacion`, `OcupacionPistaFila`, `reportes/ocupacion.html` | `reporteOcupacion` | Captura `08-reporte-ocupacion.png` | OK |
| Q12 | Productos de consumo | No implementado | — | — | FUERA |
| Q13 | Retrasos y devoluciones | No implementado | — | — | PEND |
| Q14 | Umbrales no funcionales | No implementado | — | — | PEND |

| AUDIT-01 | Marcar abono PENDIENTE/PAGADO | `PagoController.cambiarEstado`, `Pago.estado`, `PagoEstado`, `pagos/reserva.html` | `Sprint3Tests.cajeroMarcaAbonoComoPendienteYConfirma` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-02 | RBAC del cambio de estado | `SecurityConfig`, `@PreAuthorize` | `soloCajeroYAdminCambianEstadoDelAbono` | `docs/rbac/matriz-permisos.md` | OK |
| AUDIT-03 | Límite al confirmar abono | `PagoController.cambiarEstado` | `confirmarAbonoQueSuperaTotalEsRechazado` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-04 | No pagar reservas finalizadas | `PagoController.registrar` | `pagoSobreReservaFinalizadaEsRechazado` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-05 | Filtro con solo `hasta` | `ReporteController.ingresos` | `reporteConSoloHastaIncluyeHistorial` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-06 | Privacidad en disponibilidad | `DisponibilidadController`, `reservas/disponibilidad.html` | `disponibilidadNoExponeDatosAjenos` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-07 | Favicon público | `SecurityConfig`, `favicon.svg` | `faviconSvgEsPublico` | `docs/auditoria/correcciones.md` | OK |
| AUDIT-08 | Comprobante de caja | `PagoController.comprobante`, `pagos/comprobante.html` | `comprobanteSoloParaCajaYAdministracion` | `docs/manual-usuario.md` | OK |
| NFR-01…07 | Requisitos no funcionales | `docs/sdd/especificacion-sdd.md` §7 | Suite completa + revisiones | `docs/sdd/especificacion-sdd.md` | Parcial: NFR-04 y Q14 pendientes de umbrales |

## Resumen

- **24 requisitos funcionales con implementación verificada** (SDD-01…SDD-24), con desviaciones del plan registradas en la SDD v1.2 §8.
- **23/23 escenarios del Sprint 3** (15 obligatorios + 8 de auditoría) ejecutados sobre MySQL real.
- **73/73 pruebas** de la suite completa.
- **12 capturas reales** enlazadas desde el manual de usuario.
- **NFR-04 y Q14** siguen pendientes de umbrales medibles; Q12/Q13 están fuera de alcance. No se inventaron reglas.
