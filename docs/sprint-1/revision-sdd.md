# Sprint 1 — Revisión SDD previa a cada funcionalidad

Fecha: 2026-11-20  
Regla aplicada: antes de implementar cada funcionalidad se revisaron su requisito EARS y su criterio Given/When/Then en `docs/sdd/especificacion-sdd.md`. Cuando existió una duda abierta, se conservó la duda y se evitó inventar una regla de negocio.

---

## 1. SDD-01 — Inicio de sesión

- **Requisito EARS revisado:** Cuando el usuario envíe credenciales válidas, el sistema deberá iniciar sesión y mostrar las opciones autorizadas para su rol.
- **Criterio revisado:** Given un administrador activo. When ingresa correo y clave correctos. Then accede al panel de administración.
- **Decisión de implementación:** Formulario `/login` con `th:action`, Spring Security `formLogin`, usuarios leídos desde `usuarios` mediante `UsuarioRepository` y claves BCrypt. El menú se filtra con `sec:authorize`.
- **Criterios adicionales cubiertos:** credenciales inválidas vuelven a `/login?error`; usuarios inactivos no autentican; cierre de sesión POST `/logout`.
- **Verificación:** pruebas `loginConCredencialesValidasMuestraPanel`, `loginConCredencialesInvalidasMuestraError`, `usuarioInactivoNoPuedeIniciarSesion` y smoke HTTP.

## 2. SDD-02 — Gestión de pistas

- **Requisito EARS revisado:** Cuando el administrador cree o edite una pista con datos válidos, el sistema deberá guardar los cambios.
- **Criterio revisado:** Given el formulario de pista. When se guardan código y capacidad válidos. Then la pista aparece en el listado.
- **Decisión de implementación:** `PistaController` con listado, alta, edición y búsqueda; `PistaRepository` para persistencia; código normalizado a mayúsculas y sin espacios; código duplicado rechazado en el controlador respetando la regla confirmada “los códigos de pista son únicos”.
- **Datos ficticios:** cuatro pistas `P-01`…`P-04`, identificadas como ficticias, en `db/data.sql` (responde a Q11 sin inventar capacidades reales).
- **Verificación:** pruebas `crearPistaValidaLaPersiste`, `codigoDuplicadoDePistaEsRechazado` y smoke HTTP con alta real.

## 3. SDD-04 — Gestión de tarifas

- **Requisito EARS revisado:** Cuando el administrador registre una tarifa válida, el sistema deberá permitir consultarla al crear una reserva.
- **Criterio revisado:** Given una tarifa activa. When se abre el formulario de reserva. Then la tarifa está disponible para selección.
- **Decisión de implementación:** Sprint 1 entrega alta, edición, listado y filtro de tarifas, con campo `activa`. La selección dentro del formulario de reservas queda para Sprint 2, según la trazabilidad de la especificación.
- **Regla confirmada aplicada:** precio y duración positivos (regla 8 de la sección 4).
- **Verificación:** pruebas `crearTarifaValidaQuedaActiva` y `tarifaConPrecioCeroEsRechazada`.

## 4. SDD-17 — Control de acceso

- **Requisito EARS revisado:** Mientras un usuario tenga sesión activa, el sistema deberá permitir únicamente las operaciones autorizadas para su rol.
- **Criterio revisado:** Given un recepcionista autenticado. When intenta abrir una función exclusiva del administrador. Then se deniega el acceso.
- **Decisión de implementación:** reglas en `SecurityFilterChain`. Administrador general gestiona usuarios y escrituras de maestros; técnico puede cambiar estados de pista; recepcionista, coordinador, técnico y gerente pueden consultar pistas; las tarifas son información operativa del personal; el rol cliente solo ve el aviso de portal no habilitado y no accede a módulos internos. Página `/acceso-denegado` para el rechazo.
- **Verificación:** pruebas `recepcionistaNoPuedeAccederAUsuarios`, `clienteAccedeSoloASusConsultasPermitidas`, `administradorPuedeAccederAUsuarios`, `tecnicoPuedeMarcarPistaEnMantenimiento` y smoke HTTP (403 para recepcionista en `/usuarios`).

## 5. SDD-18 — Validación de datos

- **Requisito EARS revisado:** Cuando un formulario tenga campos obligatorios vacíos o valores fuera de rango, el sistema deberá impedir el guardado y señalar los campos inválidos.
- **Criterio revisado:** Given un formulario incompleto. When se envía. Then no se guarda y se informa qué corregir.
- **Decisión de implementación:** Bean Validation en entidades y en `UsuarioForm`; `BindingResult` en cada controlador; clases `is-invalid`, `invalid-feedback` y mensajes en español en las vistas. La clave de usuario se valida manualmente para permitir dejarla vacía al editar.
- **Verificación:** pruebas `formularioIncompletoDePistaNoGuarda` y `tarifaConPrecioCeroEsRechazada`.

## 6. SDD-19 — Persistencia

- **Requisito EARS revisado:** Cuando se registre o actualice una entidad, el sistema deberá conservar el cambio en la base de datos.
- **Criterio revisado:** Given una pista guardada. When se cierra y vuelve a abrir la consulta. Then los datos continúan disponibles.
- **Decisión de implementación:** MySQL 8 con `ddl-auto=validate`, `schema.sql` explícito, repositorios Spring Data JPA y transacciones de `@Transactional` en controllers derivadas de `@Transactional` de Spring Data.
- **Verificación:** pruebas `crearPistaValidaLaPersiste` y `persistenciaSeConsultaDesdeBaseDeDatos` (flush + clear + consulta MySQL).

## 7. SDD-20 — Consultas seguras

- **Requisito EARS revisado:** Cuando se filtren datos introducidos por el usuario, el sistema deberá usar consultas parametrizadas y validar entradas.
- **Criterio revisado:** Given una cadena con caracteres especiales. When se usa como filtro. Then se trata como dato y no como instrucción SQL.
- **Decisión de implementación:** búsquedas implementadas con métodos derivados de Spring Data JPA (`ContainingIgnoreCase`), sin concatenación SQL. Filtros recortados antes de consultar.
- **Verificación:** prueba `busquedaConCaracteresEspecialesEsSegura` con `' OR 1=1 --`.

## 8. SDD-21 — Actualizar estado de pista

- **Requisito EARS revisado:** Cuando el técnico o el administrador cambie el estado de una pista, el sistema deberá guardar el nuevo estado y reflejarlo en la disponibilidad.
- **Criterio revisado:** Given una pista disponible. When el técnico la cambia a mantenimiento. Then el nuevo estado queda guardado y no aparece como disponible.
- **Decisión de implementación:** acción POST `/pistas/{id}/estado` disponible para administrador y técnico; el listado refleja el estado con badges y el panel cuenta las pistas `DISPONIBLE`.
- **Pregunta abierta conservada:** Q2. Se incluyen `MANTENIMIENTO` y `FUERA_DE_SERVICIO` porque ambos aparecen en el plan, pero **no se definió** una regla de negocio que los diferencie ni que impida reservas; esa lógica pertenece a SDD-03/SDD-08 en Sprint 2 y requiere confirmación.
- **Verificación:** prueba `tecnicoPuedeMarcarPistaEnMantenimiento` con flush y recarga desde MySQL.

---

## 9. Funcionalidades deliberadamente no implementadas en Sprint 1

| Funcionalidad | Motivo |
|---------------|--------|
| Alta de clientes (SDD-05) | Q3 sin resolver: no se definió duplicado. La entidad `Cliente` existe con relación opcional a `Usuario`, sin reglas de negocio. |
| Reservas y disponibilidad (SDD-06 a SDD-10) | Sprint 2; dependen de Q2, Q4, Q5 y Q6. |
| Turnos (SDD-11, SDD-12) | Sprint 2; dependen de reservas. |
| Pagos, saldos y reportes (SDD-13 a SDD-16, SDD-24) | Sprint 3; dependen de Q9 y Q10. |
| Portal de clientes (SDD-22, SDD-23) | Q1, Q7 y Q8 sin resolver. |
| Botones o enlaces a módulos futuros | Se omiten para cumplir la regla de “no dejar botones que no hagan nada”. |

> **Nota posterior (2026-11-20):** el registro público de clientes y el módulo de reservas se implementaron después del cierre del Sprint 1 como extensión solicitada. Se mantuvieron las preguntas abiertas relevantes y se tomaron decisiones mínimas y explícitas: rol `CLIENTE` asignado en servidor, correo único, bloques configurables y `slot_key` para impedir dobles reservas.  
> **Actualización (2026-11-24):** turnos, pagos y reportes quedaron implementados en los sprints 2 y 3. Este documento conserva el estado original de la revisión del Sprint 1; el estado vigente está en `docs/sdd/especificacion-sdd.md` v1.1.

---

## 10. Conclusión de la revisión

Los ocho requisitos del Sprint 1 (SDD-01, SDD-02, SDD-04, SDD-17, SDD-18, SDD-19, SDD-20 y la parte estructural de SDD-21) quedan cubiertos por código, vistas, datos semilla y pruebas Given/When/Then. Las preguntas Q1…Q14 permanecen abiertas donde aplica y no se han transformado en reglas inventadas.
