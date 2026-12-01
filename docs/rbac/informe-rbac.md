# Informe de corrección y refuerzo RBAC — BoloAdmin

Fecha: 2026-11-20  
Alcance: autorización por rol en el Sprint 1 y extensión con Landing pública, registro de clientes y reservas reales.

---

## 1. Objetivo

Corregir los accesos que no respetaban estrictamente el rol y conservar la defensa en profundidad al incorporar nuevas rutas públicas y de reservas. Ninguna pantalla nueva debe servir como atajo al panel administrativo.

---

## 2. Capas de autorización aplicadas

| Capa | Mecanismo | Resultado |
|---|---|---|
| URL | `SecurityFilterChain` con `requestMatchers` por ruta y método HTTP. | Bloquea antes de llegar al controlador. |
| Método | `@EnableMethodSecurity` + `@PreAuthorize` en los controladores de módulos. | Segunda barrera aunque cambie el mapeo URL. |
| Negocio | Filtros `DISPONIBLE`/`activa`, validación de estado del técnico, propiedad de la reserva y `slot_key` única. | Evita operaciones válidas en forma pero inválidas en negocio. |
| Vista | `sec:authorize` y plantillas separadas por rol. | Oculta acciones no permitidas; nunca es la única barrera. |
| Datos | BCrypt, correo único, usuario inactivo no autentica, sin ID de sesión en la URL. | Reduce suplantación y manipulación. |

### Rutas añadidas

| Ruta | Acceso | Nota |
|---|---|---|
| `/`, `/privacidad`, `/terminos`, `/registro` | Público | Landing independiente, legales y alta de clientes. |
| `/reservas`, `/reservas/**` | Solo `CLIENTE` | Alta, historial propio y cancelación. |
| `/recepcion/**` | `ADMIN_GENERAL`, `RECEPCIONISTA` | Panel agregado de reservas. |

---

## 3. Reglas concretas corregidas

- El administrador general es el único que escribe en maestros (`/pistas`, `/tarifas`, `/usuarios`).
- El técnico solo puede enviar `MANTENIMIENTO`; cualquier otro estado es rechazado por URL y por validación en el controlador.
- El cliente ve pistas disponibles y tarifas activas en vistas propias; `/usuarios` y `/recepcion/reservas` devuelven 403.
- El gerente solo consulta indicadores agregados en su dashboard; no accede a listados operativos.
- `/mi-perfil` usa `authentication.getName()`, sin identificadores editables en la URL.
- `RegistroController` asigna `ROL.CLIENTE` en servidor y crea el `Cliente` vinculado: el formulario no puede escalar privilegios.
- `ReservaController` verifica pista disponible, tarifa activa, bloque horario permitido y solapamiento real antes de persistir. Al cancelar se conserva el historial, se cambia el estado y se libera la clave única del bloque.

### Redirect después del login

`defaultSuccessUrl("/dashboard")` se dejó sin el flag `true` para respetar la solicitud guardada por Spring Security. En Spring Security 7 la redirección real observada en MockMvc y HTTP es `http://localhost:8080/reservas?continue`, que vuelve al módulo de reservas sin alterar el comportamiento de quien entra directo a `/login` (va a `/dashboard`). Las pruebas de RBAC y Sprint 1 que esperan `/dashboard` desde login directo siguen pasando.

---

## 4. Verificación

### Automatizada

```powershell
.\mvnw.cmd -B test
```

Resultado: **37 pruebas, 0 fallos, 0 errores**.

| Clase | Pruebas | Cobertura relevante |
|---|---:|---|
| `BoloAdminApplicationTests` | 1 | Contexto Spring sobre MySQL. |
| `Sprint1AcceptanceTests` | 14 | Criterios Given/When/Then del Sprint 1. |
| `RbacAuthorizationTests` | 11 | Siete roles, accesos permitidos y 403. |
| `LandingYReservasTests` | 11 | Landing pública, registro, doble reserva, cancelación, recepción y render de errores. |

### Smoke HTTP real

Con cookies y tokens CSRF reales contra `localhost:8080`:

- La Landing carga con pistas/tarifas de MySQL y contacto `Por configurar`.
- `/registro` renderiza 200; un envío inválido vuelve a 200 con errores de campo; un envío válido redirige a `/login?registro`.
- `RESERVAR AHORA` sin sesión redirige a `/login` y, tras autenticarse, vuelve a `/reservas`.
- Alta, doble reserva rechazada, cancelación y re-reserva funcionan.
- La reserva aparece en `/recepcion/reservas`.
- Cliente recibe 403 en `/recepcion/reservas` y `/usuarios`.
- Administrador accede a `/dashboard`, `/pistas`, `/tarifas`, `/usuarios` y `/recepcion/reservas`.

Resultado: **todas las comprobaciones OK**.

---

## 5. Conclusión

La matriz de [`matriz-permisos.md`](matriz-permisos.md) refleja el estado real del código. No existen enlaces a módulos sin implementar y las nuevas rutas públicas no exponen el panel administrativo. El RBAC original del Sprint 1 queda conservado y reforzado.
