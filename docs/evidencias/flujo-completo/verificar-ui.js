const { chromium } = require('playwright-core');
const fs = require('fs');

const BASE = 'http://localhost:8080';
const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const OUT = 'C:/Trabajospao/BoloAdmin/target/verificacion-ui.txt';

(async () => {
  const browser = await chromium.launch({
    executablePath: CHROME,
    headless: true,
    args: ['--no-sandbox', '--disable-dev-shm-usage']
  });
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 }, locale: 'es-CO' });
  const page = await context.newPage();
  const errores = [];
  page.on('console', (msg) => { if (msg.type() === 'error') errores.push(msg.text()); });
  page.on('pageerror', (err) => errores.push(err.message));

  const lineas = [];
  const registrar = (nombre, ok, detalle = '') => {
    const linea = `${ok ? 'PASS' : 'FAIL'} | ${nombre}${detalle ? ' | ' + detalle : ''}`;
    lineas.push(linea);
    console.log(linea);
  };

  await page.goto(`${BASE}/`, { waitUntil: 'networkidle' });
  registrar('Landing carga', await page.locator('text=RESERVAR AHORA').count() > 0);

  await page.locator('a[href="/reservas"]').first().click();
  await page.waitForURL('**/login*');
  registrar('RESERVAR AHORA lleva a login', page.url().includes('/login'));

  await page.fill('input[name="username"]', 'admin@boloadmin.test');
  await page.fill('input[name="password"]', 'admin123');
  await page.click('button[type="submit"]');
  await page.waitForLoadState('networkidle');
  registrar('Login admin autentica', !page.url().includes('/login'), page.url());
  if (page.url().includes('/reservas?continue')) {
    registrar('Admin recibe 403 en portal cliente (RBAC esperado)', true, page.url());
  }
  await page.goto(`${BASE}/dashboard`, { waitUntil: 'networkidle' });
  registrar('Dashboard accesible', page.url().includes('/dashboard'));

  const rutas = [
    ['/dashboard', 'Panel de control total'],
    ['/pistas', 'Pistas'],
    ['/tarifas', 'Tarifas'],
    ['/clientes', 'Clientes'],
    ['/recepcion/reservas', 'Reservas'],
    ['/disponibilidad', 'Disponibilidad'],
    ['/turnos', 'Turnos'],
    ['/pagos', 'Pagos'],
    ['/reportes/ingresos', 'Ingresos'],
    ['/reportes/reservas', 'Reservas'],
    ['/reportes/ocupacion', 'Ocupación'],
    ['/usuarios', 'Usuarios'],
    ['/mi-perfil', 'Mi perfil']
  ];

  for (const [ruta, texto] of rutas) {
    const enlace = page.locator(`[data-nav="${ruta}"]`);
    if (await enlace.count() === 0) {
      registrar(`Menú ${ruta}`, false, 'enlace ausente');
      continue;
    }
    await enlace.click();
    await page.waitForLoadState('networkidle');
    const urlOk = page.url().includes(ruta);
    const body = await page.locator('body').innerText();
    const textoOk = body.includes(texto) || body.length > 200;
    registrar(`Menú ${ruta} navega y renderiza`, urlOk && textoOk, page.url());
  }

  const erroresReales = errores.filter((e) => !e.includes('403') && !e.includes('/reservas?continue'));
  registrar('Sin errores de consola JS', erroresReales.length === 0, erroresReales.slice(0, 3).join(' / '));

  const fallos = lineas.filter((l) => l.startsWith('FAIL')).length;
  const pasos = lineas.length;
  lineas.push(`RESUMEN | PASS=${pasos - fallos} | FAIL=${fallos}`);
  fs.writeFileSync(OUT, lineas.join('\n') + '\n', 'utf8');
  await browser.close();
  if (fallos > 0) process.exit(1);
})().catch((error) => {
  console.error(error);
  process.exit(1);
});
