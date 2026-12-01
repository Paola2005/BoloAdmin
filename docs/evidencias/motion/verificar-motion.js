const { chromium } = require('playwright-core');
const fs = require('fs');

const BASE = 'http://localhost:8080';
const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const OUT = 'C:/Trabajospao/BoloAdmin/docs/evidencias/motion';
fs.mkdirSync(OUT, { recursive: true });

(async () => {
  const browser = await chromium.launch({
    executablePath: CHROME,
    headless: true,
    args: ['--no-sandbox', '--disable-dev-shm-usage']
  });
  const context = await browser.newContext({
    viewport: { width: 1440, height: 1000 },
    locale: 'es-CO',
    timezoneId: 'America/Bogota'
  });
  const page = await context.newPage();
  const errores = [];
  page.on('console', (m) => { if (m.type() === 'error') errores.push(m.text()); });
  page.on('pageerror', (e) => errores.push(e.message));

  const lineas = [];
  const check = (nombre, ok, detalle = '') => {
    const l = `${ok ? 'PASS' : 'FAIL'} | ${nombre}${detalle ? ' | ' + detalle : ''}`;
    lineas.push(l);
    console.log(l);
  };

  for (const ruta of ['/css/motion.css', '/js/motion.js']) {
    const r = await page.request.get(BASE + ruta);
    check(`Recurso ${ruta}`, r.status() === 200, `HTTP ${r.status()}`);
  }

  await page.goto(BASE + '/', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);
  check('Landing motion-enhanced', await page.evaluate(() => document.documentElement.classList.contains('motion-enhanced')));
  check('Barra de progreso', await page.locator('.scroll-progress').count() === 1);
  check('Aura de cursor', await page.locator('.cursor-aura').count() === 1);
  check('Hero reveal visible', await page.locator('.hero__content.is-visible').count() === 1);
  const gradientAnim = await page.evaluate(() =>
    getComputedStyle(document.querySelector('.hero__title span')).animationName);
  check('Gradiente animado del título', gradientAnim === 'motion-gradient', gradientAnim);
  await page.screenshot({ path: OUT + '/01-landing-hero.png', fullPage: false });

  await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight * 0.35));
  await page.waitForTimeout(1200);
  const progress = await page.evaluate(() => document.querySelector('.scroll-progress').style.width);
  check('Progreso avanza al desplazar', parseFloat(progress) > 0, progress);
  await page.screenshot({ path: OUT + '/02-landing-seccion.png', fullPage: false });

  await page.goto(BASE + '/login', { waitUntil: 'networkidle' });
  await page.fill('input[name="username"]', 'admin@boloadmin.test');
  await page.fill('input[name="password"]', 'admin123');
  await page.click('button[type="submit"]');
  await page.waitForLoadState('networkidle');
  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);
  check('Panel motion-enhanced', await page.evaluate(() => document.documentElement.classList.contains('motion-enhanced')));
  check('Tarjetas escalonadas', await page.evaluate(() =>
    Array.from(document.querySelectorAll('.stat-grid [class*="col-"]')).some(el => el.style.getPropertyValue('--motion-index') !== '')));
  await page.screenshot({ path: OUT + '/03-dashboard-motion.png', fullPage: false });

  await page.goto(BASE + '/pagos', { waitUntil: 'networkidle' });
  await page.waitForTimeout(900);
  check('Filas de tabla escalonadas', await page.evaluate(() =>
    Array.from(document.querySelectorAll('.table tbody tr')).some(tr => tr.style.getPropertyValue('--motion-index') !== '')));
  const sweep = await page.evaluate(() => getComputedStyle(document.querySelector('.table-card'), '::after').animationName);
  check('Barrido animado de tabla', sweep === 'motion-sweep', sweep);
  await page.screenshot({ path: OUT + '/04-pagos-motion.png', fullPage: false });

  check('Sin errores de consola JS', errores.length === 0, errores.slice(0, 3).join(' / '));

  const fallos = lineas.filter(l => l.startsWith('FAIL')).length;
  lineas.push(`RESUMEN | PASS=${lineas.length - fallos} | FAIL=${fallos}`);
  fs.writeFileSync(OUT + '/verificacion-motion.txt', lineas.join('\n') + '\n', 'utf8');
  await browser.close();
  if (fallos > 0) process.exit(1);
})().catch(e => { console.error(e); process.exit(1); });
