const { chromium } = require('playwright-core');
(async () => {
  const b = await chromium.launch({ executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless: true, args: ['--no-sandbox'] });
  const ctx = await b.newContext({ viewport: { width: 1280, height: 800 }, reducedMotion: 'reduce' });
  const p = await ctx.newPage();
  await p.goto('http://localhost:8080/', { waitUntil: 'networkidle' });
  await p.goto('http://localhost:8080/login', { waitUntil: 'networkidle' });
  await p.fill('input[name="username"]', 'admin@boloadmin.test');
  await p.fill('input[name="password"]', 'admin123');
  await p.click('button[type="submit"]');
  await p.goto('http://localhost:8080/dashboard', { waitUntil: 'networkidle' });
  const visibles = await p.evaluate(() => {
    const cards = Array.from(document.querySelectorAll('.stat-card'));
    return cards.every(c => getComputedStyle(c).opacity === '1');
  });
  const aura = await p.locator('.cursor-aura').count();
  console.log(`reducedMotion tarjetasVisibles=${visibles} aura=${aura}`);
  await b.close();
  if (!visibles || aura !== 0) process.exit(1);
})();
