# Requisitos cumplidos y pendientes

Fecha: 2026-11-26  
Fuente de verdad: `docs/sdd/especificacion-sdd.md` v1.2 y Plan de Trabajo original.

---

## 1. Requisitos funcionales verificados

| Bloque | Requisitos | Verificación |
|---|---|---|
| Acceso y RBAC | SDD-01, SDD-17 | Login BCrypt, siete roles, menú y rutas protegidas; 403 comprobados por pruebas y HTTP. |
| Maestros | SDD-02, SDD-04, SDD-05, SDD-21 | Pistas, tarifas, clientes y usuarios con validaciones; duplicado de cliente por correo o nombre+teléfono. |
| Reservas y disponibilidad | SDD-03, SDD-06…SDD-10, SDD-22, SDD-23 | Código único, cruces semiabiertos, edición/cancelación con historial, portal del cliente, sin fuga de datos ajenos. |
| Turnos | SDD-11, SDD-12 | Inicio/fin reales, estados y liberación de pista. |
| Pagos y saldos | SDD-13, SDD-14, SDD-24 | Alta real de pagos con estado persistido; abonos múltiples; cajero/admin pueden marcar `PAGADO`/`PENDIENTE`; saldo y sobrepago bloqueado. |
| Comprobantes | Responsabilidad del cajero del plan | Comprobante de consulta de caja en `/pagos/{id}/comprobante`. |
| Reportes | SDD-15, SDD-16 y ocupación | Ingresos por fecha/rango con total real; reservas con estado y total; ocupación por pista y fecha. |
| Transversales | SDD-18, SDD-19, SDD-20 | Validación con mensajes claros, persistencia MySQL y consultas parametrizadas. |

**Resultado:** 24 de 24 requisitos SDD tienen implementación verificada, con las desviaciones del plan registradas en la SDD v1.2 §8. No se afirma que sean “idénticos al plan” donde la SDD los precisó.

---

## 2. Requisitos técnicos cumplidos

- Java 21 y Spring Boot 4.2.0 con `@Controller` y Thymeleaf.
- Bootstrap 5 servido como WebJar e identidad visual conservada.
- Spring Data JPA y MySQL 8; `ddl-auto=validate` contra `schema.sql`.
- Sin `@RestController`, APIs REST, Servlets manuales, capa `Service`, H2 ni MongoDB.
- `pagos.estado` con CHECK (`PAGADO`/`PENDIENTE`) y `clientes.correo` UNIQUE de forma idempotente.
- Consultas parametrizadas en repositorios; filtros con `@DateTimeFormat`.
- Script `db/clever-cloud.sql` validado dos veces sobre MySQL limpio tras los cambios.
- **73 pruebas automatizadas**, 0 fallos, 0 errores: 15 escenarios obligatorios del Sprint 3 + 8 de auditoría + 50 de sprints anteriores.

---

## 3. Pendientes, fuera de alcance y decisiones a ratificar

| Tema | Estado | Motivo |
|---|---|---|
| Q12 — Productos de consumo | **Fuera de alcance** | Excluido explícitamente de la primera versión. |
| Q13 — Políticas de retrasos y devoluciones | **Pendiente** | No hay regla confirmada; no se inventó una política. |
| Q14 — Umbrales de rendimiento, navegadores y “mensaje comprensible” | **Pendiente** | Requiere criterios medibles del plan. NFR-04 sigue sin umbral. |
| Configuración general del establecimiento | **Sin implementar** | No existe endpoint; no se simuló. |
| Anticipos y tarifas por franja horaria | **Pendiente** | Preguntas abiertas del plan sin respuesta documentada. |
| Estado `PENDIENTE` de reserva | **Decisión pendiente de ratificación** | La SDD eliminó el flujo; ver SDD v1.2 §8. |
| Duplicado de cliente, cancelación, medios de pago y total de reserva | **Decisiones pendientes de ratificación** | Reglas aplicadas durante los sprints sin confirmación externa documentada. |
| Edición/anulación de pagos | **No prevista** | El histórico y el cambio de estado quedan auditados; no se permite borrar pagos. |

---

## 4. Evidencias de cumplimiento

- Suite completa: `.\mvnw.cmd -B test` → **73/73**, BUILD SUCCESS.
- Sprint 3: `.\mvnw.cmd -B -Dtest=Sprint3Tests test` → **23/23**.
- Verificación integral: [`docs/evidencias/flujo-completo/verificacion-flujo.md`](evidencias/flujo-completo/verificacion-flujo.md).
- Correcciones de auditoría: [`docs/auditoria/correcciones.md`](auditoria/correcciones.md).
- Trazabilidad: [`docs/matriz-trazabilidad.md`](matriz-trazabilidad.md).
- Manual con capturas: [`docs/manual-usuario.md`](manual-usuario.md).
