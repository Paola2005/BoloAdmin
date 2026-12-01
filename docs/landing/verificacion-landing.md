# Verificación de la Landing pública

Fecha: 2026-11-20  
Método: Chrome headless controlado por Chrome DevTools Protocol (CDP) sobre `http://localhost:8080/`, más smoke HTTP con CSRF y cookies reales.

---

## 1. Composición

| Elemento | Resultado |
|---|---|
| Plantilla | `templates/landing/index.html`, independiente de `layouts/main.html` y del sidebar del panel. |
| Estilos | `static/css/landing.css`: negros profundos, orbes morado/fucsia/cian, rejilla, glassmorphism, glow y animaciones. |
| Comportamiento | `static/js/landing.js`: reveal, scrollspy, sombra al desplazarse, cierre del menú móvil y año del footer. |
| Imágenes | Cinco SVG locales en `static/images/`, sin dependencias externas para las ilustraciones. |
| Datos | `PistaRepository.findByEstadoOrderByCodigo(DISPONIBLE)` y `TarifaRepository.findByActivaTrueOrderByNombreAsc()` en cada petición. |
| Contacto | `boloadmin.contacto.*` vacío por defecto; la vista muestra `Por configurar` y no inventa datos. |

---

## 2. Escritorio 1440×900

- Viewport real: 1440 px; sin desbordamiento horizontal (`scrollWidth = 1440`).
- Hero con `VIVE LA EXPERIENCIA DEL BOWLING` y el subtítulo solicitado.
- 2 pistas disponibles y 3 tarifas activas renderizadas desde MySQL.
- 4 tarjetas de Sobre nosotros, 3 pasos de ¿Cómo reservar? y 5 imágenes de galería.
- 5 imágenes SVG cargadas correctamente (`naturalWidth > 0`).
- 5 enlaces del menú con anclas que existen en el DOM.
- Enlaces públicos `/login`, `/reservas`, `/registro`, `/privacidad` y `/terminos` presentes.
- Footer con políticas, términos y año 2026 actualizado por JS.
- 2 CTAs `Reservar ahora` apuntan a `/reservas`.
- Toggler oculto y menú visible, como corresponde al breakpoint `navbar-expand-xl`.
- Sin errores JS en consola.

## 3. Móvil 390×844

- Viewport real: 390 px; sin desbordamiento horizontal (`scrollWidth = 390`).
- Mismos contenidos, tarjetas, imágenes, anclas y enlaces que en escritorio.
- Toggler visible; menú colapsado al cargar.
- Al pulsar el toggler: `show = true`, `display != none`, `aria-expanded = true`.
- Al elegir el ancla `#pistas`: el menú se cierra correctamente.
- Sin errores JS en consola.

### Corrección detectada por esta verificación

Thymeleaf renderiza `@{/#seccion}` como `/#seccion`. El JavaScript original buscaba selectores `a[href^='#']` y pasaba `/#seccion` directamente a `document.querySelector`, lo que provocaba excepciones y evitaba que el menú móvil se cerrara. Se corrigió extrayendo el hash y usando `a[href*='#']`. Después del reinicio limpio, todas las comprobaciones pasaron.

---

## 4. Flujo de acceso desde la Landing

1. Pulsar **RESERVAR AHORA** sin sesión → 302 a `/login`.
2. Registrarse desde `/registro` o iniciar sesión como cliente.
3. Tras autenticarse → redirección a `/reservas?continue`, que carga el formulario real.
4. Confirmar reserva → aparece en el historial del cliente y en `/recepcion/reservas`.
5. Bloque ocupado → se devuelve el formulario con error de campo.
6. Cancelar → estado `Cancelada`, `slot_key` liberado y bloque disponible otra vez.

---

## 5. Evidencia

- Suite automatizada: `.\mvnw.cmd -B test` → **37/37**.
- Smoke HTTP: **todas las comprobaciones OK**.
- Verificación CDP: **RESPONSIVE LANDING: TODO OK**.
- Capturas generadas durante la verificación: `landing-desktop.png` y `landing-mobile.png` en el directorio temporal de OpenCode (no se versionan).
