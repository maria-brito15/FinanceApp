/*
 * End-to-end + accessibility checks. Requires a running stack (see README):
 *   API on API_URL (default http://localhost:8080), web app on APP_URL (default http://localhost:3000),
 *   and a Chromium/Chrome binary (CHROME_PATH, default /usr/bin/google-chrome).
 * Exits non-zero on the first failed assertion or on any serious/critical axe violation.
 */
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { createRequire } from 'node:module';
import { chromium } from 'playwright-core';

const APP = process.env.APP_URL || 'http://localhost:3000';
const CHROME = process.env.CHROME_PATH || '/usr/bin/google-chrome';
const SHOTS = process.env.SHOTS_DIR;
const axeSource = fs.readFileSync(createRequire(import.meta.url).resolve('axe-core/axe.min.js'), 'utf8');

const browser = await chromium.launch({ executablePath: CHROME, args: ['--no-sandbox'] });
const ctx = await browser.newContext({ viewport: { width: 1366, height: 800 }, locale: 'pt-BR' });
const page = await ctx.newPage();

const unexpected = [];
page.on('pageerror', (e) => unexpected.push(`pageerror: ${e.message}`));
page.on('console', (m) => {
  if (m.type() === 'error' && !/status of 40[013]|status of 429/.test(m.text())) unexpected.push(`console: ${m.text()}`);
});

let step = 0;
const ok = (msg) => console.log(`ok ${++step} - ${msg}`);
const shot = (name) => SHOTS && page.screenshot({ path: `${SHOTS}/${name}.png`, fullPage: true });

async function audit(label) {
  await page.waitForTimeout(400); // let open/close animations finish so colours are not blended
  await page.evaluate(axeSource);
  const result = await page.evaluate(() => window.axe.run(document, { runOnly: ['wcag2a', 'wcag2aa', 'wcag21aa'] }));
  const bad = result.violations.filter((v) => ['serious', 'critical'].includes(v.impact));
  assert.equal(bad.length, 0, `axe violations on ${label}:\n` +
    bad.map((v) => `  ${v.id} (${v.impact}): ${v.help} → ${v.nodes.slice(0, 3).map((n) => n.target.join(' ')).join(', ')}`).join('\n'));
  ok(`axe: no serious/critical WCAG A/AA violations on ${label}`);
}

const unique = Date.now().toString(36);
const email = `e2e-${unique}@example.com`;
const username = `e2e-${unique}`;
const PASSWORD = 'senha-segura-1';
const today = new Date();
const day = (offset) => { const d = new Date(today); d.setDate(d.getDate() - offset); return d.toISOString().slice(0, 10); };

// ---- anonymous area ---------------------------------------------------------------------
await page.goto(`${APP}/dashboard`);
await page.waitForURL('**/login');
ok('anonymous visitor is redirected to /login');
await audit('login');
await page.click('text=Esqueci minha senha');
await page.waitForURL('**/forgot-password');
await audit('forgot-password');
await page.fill('#email', 'ninguem@example.com');
await page.click('button[type=submit]');
await page.waitForSelector('.alert--info');
ok('forgot-password gives the same neutral answer for any address');
await page.goto(`${APP}/reset-password?token=invalid`);
await page.fill('#password', 'nova-senha-123'); await page.fill('#confirm', 'nova-senha-123');
await page.click('button[type=submit]');
assert.match(await page.locator('.alert--error').textContent(), /inválido ou expirado/);
ok('invalid reset link is rejected');

await page.goto(`${APP}/register`);
await audit('register');
await page.fill('#username', username); await page.fill('#email', email);
await page.fill('#password', 'curta'); await page.fill('#confirm', 'curta');
await page.click('button[type=submit]');
assert.match(await page.locator('.field__error').first().textContent(), /pelo menos 8/);
ok('registration validates password length client-side');
await page.fill('#password', PASSWORD); await page.fill('#confirm', PASSWORD);
await page.click('button[type=submit]');
await page.waitForURL('**/dashboard');
ok('registration logs the new user in');

// ---- dashboard --------------------------------------------------------------------------
await page.waitForSelector('.empty');
await audit('dashboard (empty state)');

async function add(type, title, amount, category, date) {
  await page.click('main >> text=Nova transação >> nth=0');
  await page.waitForSelector('dialog[open]');
  if (type === 'income') await page.check('input[name=type][value=income]', { force: true });
  await page.fill('#tx-title', title);
  await page.fill('#tx-amount', amount);
  await page.selectOption('#tx-category', { label: category });
  await page.fill('#tx-date', date);
  await page.click('dialog button[type=submit]');
  await page.waitForSelector('dialog[open]', { state: 'detached' });
}

await page.click('main >> text=Nova transação >> nth=0');
await page.waitForSelector('dialog[open]');
await audit('transaction dialog');
await page.click('dialog button[type=submit]');
assert.equal(await page.locator('dialog .field__error').count(), 3);
ok('empty transaction form shows three inline errors');
await page.keyboard.press('Escape');
await page.waitForSelector('dialog[open]', { state: 'detached' });
ok('Escape closes the dialog');

await add('income', 'Salário', '5000,00', 'Salário', day(1));
await add('expense', 'Supermercado', '0,10', 'Alimentação', day(0));
await add('expense', 'Padaria', '0,20', 'Alimentação', day(0));
await add('expense', 'Aluguel', '1500', 'Moradia', day(2));
await add('expense', 'Cinema antigo', '45,90', 'Lazer', day(40));
await page.waitForFunction(() => document.querySelector('.stat--hero .stat__value')?.textContent.includes('3.453,80'));
ok('balance is exact: 5000 − 0.10 − 0.20 − 1500 − 45.90 = R$ 3.453,80');
const week = await page.locator('.grid--stats .stat__value').allTextContents();
assert.match(week[1], /5\.000,00/); assert.match(week[2], /1\.500,30/);
ok('7-day totals are R$ 5.000,00 in / R$ 1.500,30 out');
await audit('dashboard (with data)');
await shot('dashboard');

// ---- history ----------------------------------------------------------------------------
await page.click('nav >> text=Transações');
await page.waitForSelector('.tx-table');
assert.equal(await page.locator('.tx-table tbody tr').count(), 5);
await audit('history');
await page.fill('#f-search', 'mercado');
assert.equal(await page.locator('.tx-table tbody tr').count(), 1);
await page.fill('#f-search', '');
await page.check('input[name=f-type][value=income]', { force: true });
assert.equal(await page.locator('.tx-table tbody tr').count(), 1);
await page.check('input[name=f-type][value=all]', { force: true });
ok('search and type filters work');

await page.click('button[aria-label="Editar Padaria"]');
await page.fill('#tx-amount', '0,25');
await page.click('dialog button[type=submit]');
await page.waitForSelector('text=Transação atualizada.');
assert.match(await page.locator('tr', { hasText: 'Padaria' }).textContent(), /0,25/);
ok('editing a transaction updates the list');

await page.click('button[aria-label="Excluir Cinema antigo"]');
await page.waitForSelector('dialog[open]');
await audit('confirm dialog');
await page.click('dialog .btn--danger');
await page.waitForSelector('text=Transação excluída.');
assert.equal(await page.locator('.tx-table tbody tr').count(), 4);
ok('deleting asks for confirmation and removes the row');

// ---- profile & credentials ------------------------------------------------------------
await page.click('nav >> text=Perfil');
await audit('profile');
await page.fill('#pw-current', 'senha-errada'); await page.fill('#pw-new', 'outra-senha-99'); await page.fill('#pw-confirm', 'outra-senha-99');
await page.click('text=Alterar senha >> nth=1');
await page.waitForSelector('.alert--error');
assert.match(await page.locator('.alert--error').textContent(), /Senha atual incorreta/);
ok('wrong current password is rejected');
await page.fill('#pw-current', PASSWORD);
await page.click('button:has-text("Alterar senha")');
await page.waitForSelector('text=Senha alterada');
ok('password change succeeds');

// ---- logout and throttling ----------------------------------------------------------
await page.reload();
await page.waitForSelector('.account__name');
ok('session survives a reload');
await page.click('button[aria-label="Sair da conta"]');
await page.waitForURL('**/login');
await page.goto(`${APP}/history`);
await page.waitForURL('**/login');
ok('after logout protected pages redirect to /login');

await page.fill('#email', email); await page.fill('#password', PASSWORD);
await page.click('button[type=submit]');
await page.waitForSelector('.alert--error');
ok('old password no longer works');
for (let i = 0; i < 5; i++) {
  await page.fill('#password', `errada-${i}`);
  await page.click('button[type=submit]');
  await page.waitForTimeout(150);
}
await page.fill('#password', 'outra-senha-99');
await page.click('button[type=submit]');
await page.waitForFunction(() => /Muitas tentativas/.test(document.querySelector('.alert--error')?.textContent || ''));
ok('repeated failures lock the login (429 message shown)');

// ---- responsive -------------------------------------------------------------------------
const api = process.env.API_URL || 'http://localhost:8080';
const fresh = await ctx.newPage();
await fresh.goto(`${APP}/login`);
// log in as a brand-new user for the responsive checks (the previous account is throttled)
const email2 = `e2e2-${unique}@example.com`;
await fresh.goto(`${APP}/register`);
await fresh.fill('#username', `e2e2-${unique}`); await fresh.fill('#email', email2);
await fresh.fill('#password', PASSWORD); await fresh.fill('#confirm', PASSWORD);
await fresh.click('button[type=submit]');
await fresh.waitForURL('**/dashboard');
for (const [name, width, height] of [['tablet', 820, 1100], ['phone', 390, 844]]) {
  await fresh.setViewportSize({ width, height });
  for (const route of ['dashboard', 'history', 'profile']) {
    await fresh.goto(`${APP}/${route}`);
    await fresh.waitForTimeout(500);
    const overflow = await fresh.evaluate(() => document.documentElement.scrollWidth > document.documentElement.clientWidth);
    assert.equal(overflow, false, `${name} ${route} overflows horizontally`);
  }
  ok(`${name}: no horizontal overflow on dashboard, history, profile`);
}
await fresh.click('button[aria-label="Abrir menu"]');
await fresh.waitForSelector('#sidebar[data-open="true"]');
await fresh.keyboard.press('Escape');
await fresh.waitForSelector('#sidebar[data-open="false"]');
ok('phone drawer opens and closes with Escape');

assert.deepEqual(unexpected, [], `unexpected browser errors:\n${unexpected.join('\n')}`);
ok('no unexpected console or page errors');
void api;
await browser.close();
console.log(`\nALL ${step} CHECKS PASSED`);
