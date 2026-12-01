# BoloAdmin

Sistema web académico para administrar un establecimiento de bolos. Construido con Spring Boot MVC, Thymeleaf, Bootstrap 5, Spring Data JPA, MySQL y Spring Security, siguiendo las restricciones del plan de trabajo: sin `@RestController`, sin Servlets manuales, sin capa `Service`, sin H2/MongoDB.

La fuente de verdad de requisitos es [`docs/sdd/especificacion-sdd.md`](docs/sdd/especificacion-sdd.md).

![BoloAdmin — Landing y panel neon](docs/evidencias/motion/01-landing-hero.png)

[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/Paola2005/BoloAdmin)

> El botón abre el blueprint en Render para crear el despliegue en plan gratuito. La URL pública de la app aparece en el dashboard de Render después de aplicarlo; no se publica una URL inventada.

## Estado actual

**Sprint 1, Sprint 2 y Sprint 3 completos y verificados; preparado para Render.com; RBAC reforzado; Landing pública, reservas, disponibilidad, turnos, pagos y reportes operativos.** Incluye login con autorización real por 7 roles, maestros, reservas con código único y control de cruces, turnos, pagos con abonos y saldo, reportes de ingresos/reservas/ocupación con datos reales y persistencia comprobada tras reinicio. Las **73 pruebas automatizadas** pasan (23 del Sprint 3, incluidas 8 de auditoría) y el smoke HTTP completo fue verificado. La Landing y el panel mantienen la identidad visual cyberpunk premium con negro profundo, morado eléctrico, fucsia neón, cian, gradientes, glow, glassmorphism e ilustraciones SVG locales.

Evidencia Sprint 1: [`docs/sprint-1/verificacion.md`](docs/sprint-1/verificacion.md).  
Evidencia Sprint 2: [`docs/sprint-2/verificacion.md`](docs/sprint-2/verificacion.md).  
Decisiones y trazabilidad Sprint 2: [`docs/sprint-2/revision-sdd.md`](docs/sprint-2/revision-sdd.md).  
Verificación visual responsive de la Landing: [`docs/landing/verificacion-landing.md`](docs/landing/verificacion-landing.md).  
Revisión SDD previa a cada funcionalidad: [`docs/sprint-1/revision-sdd.md`](docs/sprint-1/revision-sdd.md).  
Resumen ejecutivo en Word: [`docs/sprint-1/Sprint1_Funcionalidades_y_Verificacion.docx`](docs/sprint-1/Sprint1_Funcionalidades_y_Verificacion.docx).  
Matriz de permisos RBAC: [`docs/rbac/matriz-permisos.md`](docs/rbac/matriz-permisos.md).  
Informe de corrección RBAC: [`docs/rbac/informe-rbac.md`](docs/rbac/informe-rbac.md).  
Verificación Sprint 3: [`docs/sprint-3/verificacion.md`](docs/sprint-3/verificacion.md).  
Revisión SDD Sprint 3: [`docs/sprint-3/revision-sdd.md`](docs/sprint-3/revision-sdd.md).  
Manual de usuario: [`docs/manual-usuario.md`](docs/manual-usuario.md).  
Documentación técnica: [`docs/documentacion-tecnica.md`](docs/documentacion-tecnica.md).  
Matriz de trazabilidad: [`docs/matriz-trazabilidad.md`](docs/matriz-trazabilidad.md).  
Requisitos cumplidos y pendientes: [`docs/requisitos.md`](docs/requisitos.md).  
Evidencias visuales: [`docs/evidencias/sprint-3/`](docs/evidencias/sprint-3/).  
Verificación integral del flujo: [`docs/evidencias/flujo-completo/verificacion-flujo.md`](docs/evidencias/flujo-completo/verificacion-flujo.md).  
Auditoría y correcciones de 2026-11-26: [`docs/auditoria/correcciones.md`](docs/auditoria/correcciones.md).  
Capa de movimiento visual y evidencias: [`docs/evidencias/motion/README.md`](docs/evidencias/motion/README.md).

## Requisitos

- JDK 21
- MySQL 8.0 en `127.0.0.1:3306`
- Maven Wrapper incluido (`mvnw.cmd` / `mvnw`)

## Preparación de la base de datos

Ejecutar con una cuenta administradora de MySQL:

```powershell
Get-Content -Raw db\create-database.sql | & C:\mysql\bin\mysql.exe -u root --password=
```

El script crea:

- `boloadmin` (desarrollo)
- `boloadmin_test` (pruebas automatizadas)
- usuario `boloadmin` / contraseña `boloadmin` con permisos sobre ambas bases

## Configuración local

El archivo `src/main/resources/application-local.properties` contiene las credenciales de desarrollo y está excluido de Git. Para otro entorno, definir las variables `BOLOADMIN_DB_URL`, `BOLOADMIN_DB_USER`, `BOLOADMIN_DB_PASSWORD` y, opcionalmente, `BOLOADMIN_PROFILE`.

> **Importante:** la aplicación ya no precarga datos. `data.sql` solo existe en `src/test/resources` para las pruebas automatizadas. Para entrar por primera vez en una base real hay que crear el usuario administrador manualmente (ver sección Render).

## Despliegue en Render.com

El repositorio incluye `render.yaml` y `Dockerfile`. Render no tiene runtime Java nativo, por eso la app se despliega como contenedor Docker.

**Modo gratuito:** el blueprint usa `plan: free` para el web service. Render **no ofrece MySQL gratuito** (el servicio privado con disco siempre es de pago), por lo que la base de datos debe ser externa. Al crear el blueprint, Render pedirá `MYSQL_ADDON_HOST`, `MYSQL_ADDON_DB`, `MYSQL_ADDON_USER` y `MYSQL_ADDON_PASSWORD`; el puerto se fija en `3306`. También se pueden usar `BOLOADMIN_DB_URL`, `BOLOADMIN_DB_USER` y `BOLOADMIN_DB_PASSWORD` si se prefiere pasar un JDBC completo.

1. En Render: **New → Blueprint** y seleccionar este repositorio, o usar el enlace directo: https://render.com/deploy?repo=https://github.com/Paola2005/BoloAdmin
2. El blueprint crea solo `boloadmin`: web service Docker gratuito con health check en `/login`.
3. Proporciona una MySQL externa accesible desde Render. La app crea las tablas con `db/schema.sql` **sin insertar datos de prueba**.
4. Crear el primer administrador en la base real:

```sql
INSERT INTO usuarios (nombre, correo, clave_hash, rol, activo)
VALUES ('Administrador Real', 'TU_CORREO', 'HASH_BCRYPT', 'ADMIN_GENERAL', TRUE);
```

Para generar el hash se puede usar cualquier utilidad BCrypt; las credenciales de ejemplo del README solo corresponden a la base de desarrollo/pruebas.

Variables aplicadas por el blueprint:

- `BOLOADMIN_PROFILE=render`
- `MYSQL_ADDON_HOST`, `MYSQL_ADDON_PORT=3306`, `MYSQL_ADDON_DB`, `MYSQL_ADDON_USER`, `MYSQL_ADDON_PASSWORD` (pedidas al crear el blueprint)
- `PORT` (inyectado por Render; `server.port=${PORT:8080}`)

El perfil `render` está en `src/main/resources/application-render.properties`.

Límites del plan gratuito de Render: 0.1 CPU / 512 MB, suspensión tras 15 minutos sin tráfico con arranque de ~1 minuto, 750 horas de instancia al mes, sin disco persistente ni SSH. Render indica que el plan free no es para producción.

## Base de datos remota en Clever Cloud

El proyecto incluye el perfil `clevercloud` y el script `db/clever-cloud.sql`.

1. Crear y enlazar un add-on MySQL:

   ```powershell
   clever addon create mysql-addon boloadmin-db --link NOMBRE_APP
   ```

2. Ejecutar el script en la base del add-on (opcional; el arranque solo ejecuta `schema.sql` y no carga datos de demostración):

   ```powershell
   Get-Content -Raw db\clever-cloud.sql | & mysql `
     --host=$env:MYSQL_ADDON_HOST `
     --port=$env:MYSQL_ADDON_PORT `
     --user=$env:MYSQL_ADDON_USER `
     --password=$env:MYSQL_ADDON_PASSWORD `
     $env:MYSQL_ADDON_DB
   ```

3. Activar el perfil en la aplicación:

   ```powershell
   clever env set BOLOADMIN_PROFILE clevercloud
   ```

Clever Cloud inyecta automáticamente `MYSQL_ADDON_HOST`, `MYSQL_ADDON_PORT`, `MYSQL_ADDON_DB`, `MYSQL_ADDON_USER` y `MYSQL_ADDON_PASSWORD`. El perfil `clevercloud` construye la URL JDBC usando esas variables y usa TLS con `sslMode=PREFERRED`.

> No ejecutar `db/create-database.sql` en Clever Cloud: allí la base, el usuario y la contraseña los crea la plataforma. `db/clever-cloud.sql` solo crea tablas y carga datos de demostración.

## Ejecutar

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación quedará disponible en `http://localhost:8080`.

### Credenciales de demostración

Solo están presentes en la base de desarrollo y en `boloadmin_test` (semilla de pruebas). En Render o cualquier base real hay que crear los usuarios manualmente.

| Correo | Clave | Rol |
|--------|-------|-----|
| `admin@boloadmin.test` | `admin123` | Administrador general |
| `recepcion@boloadmin.test` | `recep123` | Recepcionista |
| `cajero@boloadmin.test` | `caja123` | Cajero |
| `coordinador@boloadmin.test` | `coord123` | Coordinador de pistas |
| `tecnico@boloadmin.test` | `tecn123` | Técnico de mantenimiento |
| `gerente@boloadmin.test` | `gerente123` | Gerente |
| `cliente@boloadmin.test` | `cliente123` | Cliente |

### Módulos disponibles

- `/`: Landing pública independiente del Dashboard. Muestra solo pistas `DISPONIBLE` y tarifas `activa` leídas de MySQL.
- `/registro`: alta pública de clientes. El rol `CLIENTE` se asigna siempre en el servidor y la clave se guarda con BCrypt.
- `/login`: acceso con cualquier rol. Después de entrar, Spring Security respeta la URL guardada: si el visitante pulsó **RESERVAR AHORA**, continúa en `/reservas`; si entró directo, va a `/dashboard`.
- `/dashboard`: panel distinto para cada rol; el cliente ve su portal.
- `/pistas`: alta, edición y cualquier estado para administrador; consulta operativa para recepcionista, coordinador y técnico; solo `DISPONIBLE` para cliente; técnico solo puede marcar `MANTENIMIENTO`.
- `/tarifas`: alta/edición solo para administrador; catálogo activo para recepcionista, cajero y cliente. Los cambios aparecen de inmediato en la Landing porque se consultan con JPA en cada petición.
- `/usuarios`: administración de cuentas (solo administrador general).
- `/mi-perfil`: datos de la cuenta autenticada, sin identificadores en la URL.
- `/reservas`: formulario real del cliente, disponibilidad contra la tabla `reservas`, historial propio y cancelación. Un bloque ocupado se rechaza; al cancelar se libera sin borrar el historial.
- `/recepcion/reservas`: panel real para administrador y recepcionista, con filtro por fecha, código único, jugadores y acciones por estado.
- `/recepcion/reservas/nueva`: alta administrativa con cliente real, pista, tarifa, horario explícito y número de jugadores.
- `/recepcion/reservas/{id}/editar`: modificación de reservas `CONFIRMADA` validando cruces contra las demás reservas activas.
- `/recepcion/reservas/{id}/cancelar`: cancelación con conservación de historial y liberación de la franja.
- `/clientes`: alta, búsqueda, edición, detalle y baja lógica de clientes; duplicados por correo o por nombre+teléfono.
- `/disponibilidad`: consulta por fecha e intervalo con pistas libres, ocupadas, en mantenimiento y fuera de servicio.
- `/turnos`: inicio y finalización de turnos con hora real, estados `EN_CURSO`/`FINALIZADO` y cambio de estado de la pista.
- `/pagos`: registro de pagos y abonos (administrador y cajero), consulta general, búsqueda por reserva, estado persistido `PAGADO`/`PENDIENTE` editable solo por caja/administración, saldo pendiente y comprobante imprimible.
- `/reportes/ingresos`, `/reportes/reservas`, `/reportes/ocupacion`: reportes reales para administrador y gerente, con filtros por fecha/rango y totales calculados desde MySQL.
- `/privacidad`, `/terminos`: páginas legales públicas enlazadas desde el footer.

## Landing pública y reservas

- La Landing es una plantilla propia (`templates/landing/index.html`) con CSS/JS dedicados (`static/css/landing.css`, `static/js/landing.js`) e ilustraciones SVG locales en `static/images/`. No reutiliza el layout ni el sidebar del panel.
- Secciones: navegación responsive, hero, Sobre nosotros, Pistas, Tarifas, ¿Cómo reservar?, Galería, Contacto, CTA y footer con políticas y términos.
- Pistas y tarifas se obtienen con `PistaRepository` y `TarifaRepository`; no hay datos inventados en la vista.
- El contacto se configura con `BOLOADMIN_CONTACTO_TELEFONO`, `BOLOADMIN_CONTACTO_CORREO`, `BOLOADMIN_CONTACTO_DIRECCION`, `BOLOADMIN_CONTACTO_HORARIO`, `BOLOADMIN_CONTACTO_FACEBOOK`, `BOLOADMIN_CONTACTO_INSTAGRAM` y `BOLOADMIN_CONTACTO_WHATSAPP`. Sin configuración, la vista muestra `Por configurar` y oculta las redes vacías.
- Los bloques horarios se ajustan en `boloadmin.reservas.horarios`. `horaFin` se calcula desde la duración de la tarifa y `slot_key` única evita dobles reservas.
- Turnos, pagos, saldos y reportes están implementados con rutas y botones reales; no hay páginas ficticias. Sprint 3 añadió `/pagos/**` y `/reportes/**` con RBAC estricto y evidencias reales en `docs/evidencias/sprint-3/`.

## Rediseño visual

La identidad del panel se centraliza en `src/main/resources/static/css/boloadmin.css` y se complementa con `src/main/resources/static/js/boloadmin.js`:

- Fondo negro/azul profundo con orbes, rejilla geométrica y líneas de escaneo.
- Paneles glassmorphism con bordes neón, sombras de color y profundidad.
- Sidebar futurista con logo, iconos iluminados, estado del sistema y menú móvil deslizante.
- Dashboard con tarjetas de indicadores, contadores animados, gráfico donut CSS, barras de capacidad y listas de tarifas.
- Tablas, formularios, modales, alertas, badges de estado, botones y páginas de login/error/acceso denegado con el mismo lenguaje visual.
- Tipografía Orbitron/Space Grotesk con fallbacks locales.
- Diseño responsive verificado en escritorio y móvil, sin desbordamiento horizontal de página.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas usan la base `boloadmin_test`, independiente de la de desarrollo. La suite completa ejecuta **73 pruebas, 0 fallos y 0 errores**. Las suites por sprint:

```powershell
.\mvnw.cmd -B -Dtest=Sprint1AcceptanceTests test   # 14/14
.\mvnw.cmd -B -Dtest=Sprint2Tests test             # 13/13
.\mvnw.cmd -B -Dtest=Sprint3Tests test             # 23/23
```

Empaquetado y ejecución:

```powershell
.\mvnw.cmd -B -DskipTests package
java -jar target\BoloAdmin-1.jar
```

## Estructura

```
src/main/java/com/example/boloadmin/
├── BoloAdminApplication.java
├── controller/    # controladores @Controller (incluye dto/)
├── domain/        # entidades JPA y enums
├── repository/    # 7 interfaces de Spring Data JPA (incluye PagoRepository)
└── security/      # configuración de Spring Security
src/main/resources/
├── application.properties
├── application-local.properties  # ignorado por Git
├── db/            # schema.sql y data.sql (pagos, reservas y turnos)
├── static/css/    # boloadmin.css y landing.css
├── static/images/ # ilustraciones SVG locales de la Landing
├── static/js/     # boloadmin.js y landing.js
└── templates/     # vistas Thymeleaf (landing/, clientes/, reservas/, turnos/, pagos/, reportes/, fragments/, layouts/)
docs/
├── evidencias/    # capturas reales del Sprint 3
├── landing/       # verificación responsive de la Landing
├── rbac/          # matriz de permisos e informe de corrección
├── sdd/           # especificación SDD-01…24 v1.1
├── sprint-1/      # plan, evidencias y revisiones
├── sprint-2/      # revisión SDD, 13 pruebas y verificación HTTP
├── sprint-3/      # 15 escenarios, smoke HTTP y decisión SDD
├── documentacion-tecnica.md
├── manual-usuario.md
├── matriz-trazabilidad.md
└── requisitos.md
db/                 # create-database.sql y clever-cloud.sql (idempotente, con pagos)
```
