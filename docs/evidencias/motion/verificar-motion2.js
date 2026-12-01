const { chromium } = require('playwright-core');
const fs = require('fs');

const BASE = 'http://localhost:8080';
const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const OUT = 'C:/Trabajospao/BoloAdmin/docs/evidencias/motion';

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

  const esperar = async (destino, condicion, limite = 2500) => {
    const inicio = Date.now();
    while (Date.now() - inicio < limite) {
      if (condicion(await destino.evaluate(() => ({
        wipe: document.querySelectorAll('.page-wipe').length,
        aura: document.querySelectorAll('.cursor-aura').length,
        opacity: document.querySelector('.section-title')
          ? getComputedStyle(document.querySelector('.section-title')).opacity : '1'
      })))) {
        return true;
      }
      await destino.waitForTimeout(50);
    }
    return false;
  };

  // Barrido de entrada presente justo después de cargar
  await page.goto(BASE + '/', { waitUntil: 'commit' });
  let wipeVisto = false;
  for (let intento = 0; intento < 12; intento += 1) {
    if (await page.evaluate(() => !!document.querySelector('.page-wipe'))) { wipeVisto = true; break; }
    await page.waitForTimeout(50);
  }
  check('Barrido de entrada', wipeVisto);
  await esperar(page, (estado) => estado.wipe === 0);
  const wipeRestante = await page.evaluate(() => document.querySelectorAll('.page-wipe').length);
  check('Barrido se retira solo', wipeRestante === 0, String(wipeRestante));

  const clip = await page.evaluate(() =>
    getComputedStyle(document.querySelector('.section-title')).animationName);
  check('Recorte animado de títulos', clip.includes('motion-clip'), clip);

  const ripple = await page.evaluate(() => {
    const boton = document.querySelector('.landing-btn');
    const r = boton.getBoundingClientRect();
    boton.dispatchEvent(new PointerEvent('pointerdown', {
      bubbles: true, clientX: r.left + 20, clientY: r.top + 20
    }));
    return boton.querySelectorAll('.motion-ripple').length;
  });
  check('Ripple al pulsar', ripple > 0, String(ripple));

  await page.evaluate(() => {
    document.documentElement.style.scrollBehavior = 'auto';
    document.querySelector('.gallery-card img').scrollIntoView({ block: 'center' });
    window.dispatchEvent(new Event('scroll'));
  });
  await page.waitForTimeout(500);
  const translate = await page.evaluate(() =>
    Array.from(document.querySelectorAll('.gallery-card img'))
      .map((img) => img.style.translate)
      .find((valor) => valor && valor !== '0px 0px') || '');
  check('Paralaje de galería', translate !== '', translate);
  await page.screenshot({ path: OUT + '/05-landing-motion-plus.png', fullPage: false });

  await page.goto(BASE + '/login', { waitUntil: 'networkidle' });
  await page.waitForTimeout(500);
  await page.evaluate(() => document.querySelector('input[name="username"]').focus());
  await page.waitForTimeout(120);
  const colorLabel = await page.evaluate(() =>
    getComputedStyle(document.querySelector('label[for="correo"]')).color);
  check('Etiqueta reacciona al foco', colorLabel === 'rgb(34, 211, 238)', colorLabel);
  await page.screenshot({ path: OUT + '/06-login-motion-plus.png', fullPage: false });

  await page.fill('input[name="username"]', 'admin@boloadmin.test');
  await page.fill('input[name="password"]', 'admin123');
  await page.click('button[type="submit"]');
  await page.waitForLoadState('networkidle');
  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);

  const meter = await page.evaluate(() =>
    getComputedStyle(document.querySelector('.stat-meter span')).animationName);
  check('Barras de indicador animadas', meter === 'motion-meter', meter);

  const card = page.locator('.stat-card').first();
  const box = await card.boundingBox();
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
  await page.waitForTimeout(250);
  check('Inclinación 3D de tarjeta',
    await card.evaluate((el) => el.classList.contains('is-tilting')));
  await page.screenshot({ path: OUT + '/07-dashboard-motion-plus.png', fullPage: false });

  await page.goto(BASE + '/pagos', { waitUntil: 'networkidle' });
  await page.waitForTimeout(700);
  const filas = await page.evaluate(() =>
    Array.from(document.querySelectorAll('.table tbody tr'))
      .slice(0, 3)
      .every((tr) => getComputedStyle(tr).animationName === 'motion-rise'));
  check('Filas de tabla con animación configurada', filas);
  await page.screenshot({ path: OUT + '/08-pagos-motion-plus.png', fullPage: false });

  check('Sin errores de consola JS', errores.length === 0, errores.slice(0, 3).join(' / '));

  const fallos = lineas.filter(l => l.startsWith('FAIL')).length;
  lineas.push(`RESUMEN | PASS=${lineas.length - fallos} | FAIL=${fallos}`);
  fs.writeFileSync(OUT + '/verificacion-motion2.txt', lineas.join('\n') + '\n', 'utf8');

  // Verificación separada con movimiento reducido, en navegador nuevo.
  const browserReduce = await chromium.launch({
    executablePath: CHROME,
    headless: true,
    args: ['--no-sandbox', '--disable-dev-shm-usage']
  });
  const ctxReduce = await browserReduce.newContext({
    viewport: { width: 1280, height: 800 },
    reducedMotion: 'reduce'
  });
  const pReduce = await ctxReduce.newPage();
  await pReduce.goto(BASE + '/', { waitUntil: 'networkidle' });
  await esperar(pReduce, (estado) =>
    estado.wipe === 0 && estado.aura === 0 && estado.opacity === '1');
  const reduceOk = await pReduce.evaluate(() => {
    const title = document.querySelector('.section-title');
    return {
      wipe: document.querySelectorAll('.page-wipe').length,
      aura: document.querySelectorAll('.cursor-aura').length,
      opacity: title ? getComputedStyle(title).opacity : 'sin-titulo'
    };
  });
  reduceOk.titleVisible = reduceOk.opacity === '1';
  const reduceLine = `RESUMEN-REDUCED | PASS=${reduceOk.wipe === 0 && reduceOk.aura === 0 && reduceOk.titleVisible ? 3 : 0}/3 | wipe=${reduceOk.wipe} aura=${reduceOk.aura} opacity=${reduceOk.opacity}`;
  console.log(reduceLine);
  fs.appendFileSync(OUT + '/verificacion-motion2.txt', reduceLine + '\n', 'utf8');

  await browser.close();
  await browserReduce.close();
  if (fallos > 0 || reduceOk.wipe !== 0 || reduceOk.aura !== 0 || !reduceOk.titleVisible) process.exit(1);
})().catch(e => { console.error(e); process.exit(1); });
