# Evidencias de la capa de movimiento

Fecha: 26 de noviembre de 2026  
Cambio: capa adicional de animaciones en panel y Landing, sin modificar la lógica de negocio ni la identidad visual.

## Archivos nuevos

- `src/main/resources/static/css/motion.css`
- `src/main/resources/static/js/motion.js`

Se cargan después de `boloadmin.css` / `landing.css` y de sus scripts correspondientes en:

- `templates/layouts/main.html` (todo el panel)
- `templates/landing/index.html`
- `templates/login.html`, `registro.html`, `error.html`
- `templates/informacion/privacidad.html` y `terminos.html`

## Ronda 1 — base

| Superficie | Efecto |
|---|---|
| Todas las páginas | Barra de progreso de lectura fija en la parte superior. |
| Desktop con mouse | Aura neón suave que sigue al cursor, con cambio de tono. |
| Títulos | Entrada con desplazamiento y desenfoque. |
| Tarjetas del panel y paneles principales | Entrada escalonada. |
| Tablas | Filas con entrada escalonada y barrido luminoso en el borde superior. |
| Botones principales | Barrido de brillo al pasar el cursor y punto de luz que sigue al puntero. |
| Menú lateral | Indicador vertical animado en el enlace activo. |
| Badges de estado | Respiración sutil. |
| Tarjetas de pista | Resplandor pulsante. |
| Landing | Paralaje del hero, gradiente animado del título y revelado escalonado. |
| Reloj en vivo | Latido cada segundo. |
| Modales, dropdowns y alertas | Entradas animadas. |

## Ronda 2 — many more animations

| Superficie | Efecto |
|---|---|
| Todas las páginas | Barrido luminoso de entrada al cargar (`page-wipe`), que se retira solo. |
| Botones, credenciales de login y logout | Ripple circular en el punto exacto del clic. |
| Tarjetas `.glass-card` y `.stat-card` | Inclinación 3D sutil siguiendo al cursor. |
| Menú lateral, topbar, hero, acciones, credenciales, menú de Landing y footer | Entradas escalonadas adicionales. |
| Títulos de sección | Revelado por recorte tipo `clip-path` además de la entrada. |
| Barras de indicadores y capacidad | Carga animada desde cero con `scaleX`. |
| Formularios | La etiqueta se ilumina y se desplaza cuando el campo recibe foco; pulso de foco en el control. |
| Tarjetas vacías | Flotación suave continua. |
| Tarjeta lateral del hero | Flotación continua tras su entrada. |
| Marca BoloAdmin | Giro elástico al pasar el cursor. |
| Iconos de estado y tarifas | Microanimación al hacer hover. |
| Landing | Líneas de pista en movimiento, pulso de la tarifa destacada, número de pasos flotante e iconos de kicker animados. |
| Galería | Paralaje independiente por imagen sin interferir con el zoom de hover. |
| Progreso y aura | Pulso de brillo y cambio de tono continuos. |

## Accesibilidad

- Todo se reduce o desactiva con `prefers-reduced-motion: reduce`.
- Verificado en navegador: sin barrido de entrada, sin aura de cursor y títulos visibles con opacidad `1`.

## Verificación

| Archivo | Resultado |
|---|---|
| `verificacion-motion.txt` | 13 PASS / 0 FAIL |
| `verificacion-motion2.txt` | 10 PASS / 0 FAIL + `RESUMEN-REDUCED PASS=3/3` |
| Consola del navegador | 0 errores JS |
| Suite completa | 73/73 pruebas, BUILD SUCCESS |

Capturas reales:

- `01-landing-hero.png`
- `02-landing-seccion.png`
- `03-dashboard-motion.png`
- `04-pagos-motion.png`
- `05-landing-motion-plus.png`
- `06-login-motion-plus.png`
- `07-dashboard-motion-plus.png`
- `08-pagos-motion-plus.png`

Para repetir:

```powershell
node 'docs\evidencias\motion\verificar-motion.js'
node 'docs\evidencias\motion\verificar-motion2.js'
node 'docs\evidencias\motion\verificar-reduced.js'
```

Requiere `playwright-core` y Chrome en `C:/Program Files/Google/Chrome/Application/chrome.exe`.
