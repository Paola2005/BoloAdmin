# Sprint 1 — Base del sistema y configuración

Meta del plan de trabajo: contar con una aplicación ejecutable, una base de datos inicial y los módulos maestros.

## Objetivo del Sprint 1
Dejar BoloAdmin ejecutable con MySQL, arquitectura MVC/JPA/Security, modelo de datos inicial, inicio de sesión por roles y formularios/consultas de pistas y tarifas.

## Backlog del Sprint 1

| # | Tarea | Requisitos | Criterio de terminado |
|---|-------|------------|------------------------|
| 1 | Verificar Java, Maven Wrapper, MySQL y puertos | Preparación | `mvnw -version` y conexión a MySQL confirmados. |
| 2 | Crear proyecto y dependencias obligatorias | Preparación | `pom.xml` sin H2, con Web/MVC, Thymeleaf, JPA, MySQL, Security, Validation, Bootstrap, pruebas. |
| 3 | Configurar MySQL y credenciales locales | SDD-19 | Bases `boloadmin` y `boloadmin_test` creadas; usuario `boloadmin` con permisos. |
| 4 | Organizar paquetes y documentación SDD | NFR-05, NFR-07 | `docs/sdd/especificacion-sdd.md` con SDD-01…24 y preguntas abiertas. |
| 5 | Diseñar entidades y relaciones | SDD-02, SDD-04, SDD-19, Q1, Q2 | Entidades `Usuario`, `Cliente`, `Pista`, `Tarifa` y repositorios JPA. |
| 6 | Implementar login y autorización por rol | SDD-01, SDD-17 | Login funcional, sesión, hash BCrypt, reglas por rol, acceso denegado. |
| 7 | Pistas: listado, alta, edición y estado | SDD-02, SDD-18, SDD-19, SDD-21 | Formularios validados y datos persistentes. |
| 8 | Tarifas: listado, alta y edición | SDD-04, SDD-18, SDD-19 | Formularios validados y datos persistentes. |
| 9 | Usuarios: consulta y formulario | Rol administrador | Alta/edición de usuarios con rol y estado activo. |
| 10 | Pruebas funcionales del Sprint 1 | SDD-01, 02, 04, 17, 18, 19, 20, 21 | Escenarios Given/When/Then ejecutados y evidenciados. |
| 11 | Sprint Review y Retrospective | Scrum | Resultados registrados en `docs/sprint-1/verificacion.md`. |

## Dependencias
- La tarea 5 depende de la 3.
- La tarea 6 depende de la 5 (necesita `Usuario` y `Role`).
- Las tareas 7, 8 y 9 dependen de la 6.
- La tarea 10 depende de las tareas 6 a 9.

## Fuera del alcance del Sprint 1
Clientes y reservas (Sprint 2), disponibilidad, turnos, pagos, reportes y portal de clientes. Las preguntas abiertas Q1…Q14 permanecen registradas en la especificación y no se resuelven con reglas inventadas.
