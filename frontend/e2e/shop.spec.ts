import { createHmac, randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';

const EVIDENCE = '../docs/evidencias';
const PHRASE = randomUUID();
const email = `demo-${randomUUID().slice(0, 8)}@example.com`;
const SEARCH_BUTTON = { name: 'Buscar', exact: true };

/** Cualquier error de consola, incluida una violación de CSP, hace fallar la prueba. */
function failOnConsoleErrors(page: Page) {
  const errors: string[] = [];
  page.on('console', (message) => message.type() === 'error' && errors.push(message.text()));
  page.on('pageerror', (error) => errors.push(error.message));
  return () => expect(errors).toEqual([]);
}

async function expectAccessible(page: Page) {
  const { violations } = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze();
  expect(violations.map(({ id, nodes }) => `${id}: ${nodes[0]?.html}`)).toEqual([]);
}

test.describe.configure({ mode: 'serial' });

test('registro, búsqueda, pedido e historial', async ({ browser }) => {
  const size = { width: 1280, height: 800 };
  const context = await browser.newContext({ viewport: size, recordVideo: { dir: 'test-results/video', size } });
  const page = await context.newPage();
  const assertNoErrors = failOnConsoleErrors(page);
  // Pausas breves para que el video de demostración se pueda seguir.
  const beat = () => page.waitForTimeout(700);

  await page.goto('/');
  await expect(page.getByText(/^\d+ productos$/)).toBeVisible();
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/01-catalogo.png` });
  await beat();

  await page.getByRole('link', { name: 'Ingresar' }).click();
  await page.getByRole('link', { name: 'Crear cuenta' }).click();
  await page.getByLabel('Nombre completo').fill('Valentina Rojas');
  await page.getByLabel('Correo').fill(email);
  await page.getByLabel('Contraseña', { exact: true }).fill(PHRASE);
  await page.getByLabel('Repite la contraseña').fill(PHRASE);
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/02-registro.png` });
  await beat();
  await page.getByRole('button', { name: 'Crear cuenta' }).click();
  await expect(page.getByRole('link', { name: 'Mis pedidos' })).toBeVisible();

  await page.getByLabel('Nombre').fill('audí');
  await page.getByLabel('Categoría').selectOption('ELECTRONICS');
  await page.getByLabel('Precio máximo').fill('200');
  await page.getByRole('button', SEARCH_BUTTON).click();
  await expect(page.getByText('1 producto', { exact: true })).toBeVisible();
  await page.screenshot({ path: `${EVIDENCE}/03-busqueda.png` });
  await beat();

  await page.getByRole('link', { name: 'Audífonos Aurora' }).click();
  await page.getByRole('button', { name: 'Agregar al carrito' }).click();
  await expect(page.getByRole('link', { name: 'Ver carrito (1)' })).toBeVisible();
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/04-detalle.png` });
  await beat();
  await page.getByRole('link', { name: 'Ver carrito (1)' }).click();
  await page.getByRole('button', { name: 'Agregar una unidad de Audífonos Aurora' }).click();
  await page.getByLabel('Dirección').fill('Carrera 7 # 71-21');
  await page.getByLabel('Ciudad').fill('Bogotá');
  await page.getByLabel('Código postal').fill('110231');
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/05-carrito.png` });
  await beat();
  await page.getByRole('button', { name: 'Confirmar pedido' }).click();

  await expect(page.getByText(/Pedido confirmado/)).toBeVisible();
  await expect(page.getByText('2 × Audífonos Aurora')).toBeVisible();
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/06-historial.png` });
  await beat();

  // La sesión sobrevive a recargar sin que exista un token en el almacenamiento.
  await page.reload();
  await expect(page.getByText('2 × Audífonos Aurora')).toBeVisible();
  const stored = await page.evaluate(() => JSON.stringify({ ...localStorage, ...sessionStorage }) + document.cookie);
  expect(stored).not.toMatch(/eyJ|refresh_token/);

  await page.getByRole('button', { name: 'Cerrar sesión' }).click();
  await expect(page.getByRole('link', { name: 'Ingresar' })).toBeVisible();
  await beat();
  assertNoErrors();
  await context.close();
  await page.video()?.saveAs(`${EVIDENCE}/demo.webm`);
});

test('el historial sigue disponible al volver a ingresar', async ({ page }) => {
  await page.goto('/pedidos');
  await page.getByLabel('Correo').fill(email);
  await page.getByLabel('Contraseña').fill(PHRASE);
  await page.screenshot({ path: `${EVIDENCE}/07-ingreso.png` });
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByText('2 × Audífonos Aurora')).toBeVisible();
});

test('dos pestañas comparten carrito y cierre de sesión, y recargar no expulsa', async ({ context, page }) => {
  await page.goto('/ingresar');
  await page.getByLabel('Correo').fill(email);
  await page.getByLabel('Contraseña').fill(PHRASE);
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByRole('link', { name: 'Mis pedidos' })).toBeVisible();

  // Más recargas por minuto que el cupo de intentos de contraseña, varias sin esperar la respuesta.
  for (let i = 0; i < 25; i++) await page.goto('/pedidos', { waitUntil: i % 2 ? 'commit' : 'load' });
  await expect(page.getByText('2 × Audífonos Aurora')).toBeVisible();

  const other = await context.newPage();
  await other.goto('/?name=lampara');
  await other.getByRole('link', { name: /Lámpara/ }).first().click();
  await other.getByRole('button', { name: 'Agregar al carrito' }).click();
  await expect(page.getByRole('link', { name: 'Carrito, 1 artículo' })).toBeVisible();

  await page.getByRole('button', { name: 'Cerrar sesión' }).click();
  await expect(page).toHaveURL('/');
  await expect(other.getByRole('link', { name: 'Ingresar' })).toBeVisible();
});

test('el carrito avisa si el precio mostrado quedó viejo', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('link', { name: 'Cafetera Alba' }).click();
  expect(await page.evaluate(() => window.scrollY)).toBe(0);
  await page.getByRole('button', { name: 'Agregar al carrito' }).click();
  await page.evaluate(() => {
    const cart = JSON.parse(localStorage.getItem('elcrack.cart') ?? '[]') as { price: number }[];
    localStorage.setItem('elcrack.cart', JSON.stringify(cart.map((item) => ({ ...item, price: 0.01 }))));
  });
  await page.goto('/carrito');
  await expect(page.getByText(/Actualizamos tu carrito/)).toBeVisible();
  await expect(page.getByText('0,01')).toBeHidden();
  await expectAccessible(page);
});

/** Lo que haría la aplicación de autenticación del teléfono. */
function authenticatorCode(secret: string, step = Math.floor(Date.now() / 30_000)) {
  const bits = [...secret].map((char) => 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567'.indexOf(char).toString(2).padStart(5, '0')).join('');
  const key = Buffer.from((bits.match(/.{8}/g) ?? []).map((byte) => parseInt(byte, 2)));
  const counter = Buffer.alloc(8);
  counter.writeBigInt64BE(BigInt(step));
  const hash = createHmac('sha1', key).update(counter).digest();
  const offset = (hash.at(-1) ?? 0) & 0xf;
  return ((hash.readUInt32BE(offset) & 0x7fffffff) % 1_000_000).toString().padStart(6, '0');
}

const MAILBOX = process.env.MAIL_URL ?? 'http://localhost:8025';

test('activa el segundo factor, recupera la contraseña por correo e ingresa en dos pasos', async ({ page, request }) => {
  const assertNoErrors = failOnConsoleErrors(page);
  const account = `mfa-${randomUUID().slice(0, 8)}@example.com`;
  const renewed = randomUUID();
  await page.goto('/registro');
  await page.getByLabel('Nombre completo').fill('Valentina Rojas');
  await page.getByLabel('Correo').fill(account);
  await page.getByLabel('Contraseña', { exact: true }).fill(PHRASE);
  await page.getByLabel('Repite la contraseña').fill(PHRASE);
  await page.getByRole('button', { name: 'Crear cuenta' }).click();

  await page.getByRole('link', { name: 'Seguridad de la cuenta' }).click();
  await page.getByLabel('Contraseña actual').fill(PHRASE);
  await page.getByRole('button', { name: 'Activar segundo factor' }).click();
  await expect(page.getByRole('img', { name: /Código QR/ })).toBeVisible();
  await expectAccessible(page);
  const secret = await page.getByText(/^[A-Z2-7]{32}$/).innerText();
  await page.getByLabel('Código', { exact: true }).fill(authenticatorCode(secret));
  await page.getByRole('button', { name: 'Confirmar' }).click();
  const recoveryCodes = page.getByRole('list', { name: 'Códigos de respaldo' }).getByRole('listitem');
  await expect(recoveryCodes).toHaveCount(10);
  await expectAccessible(page);
  const recoveryCode = await recoveryCodes.first().innerText();
  await page.getByRole('button', { name: 'Ya los guardé' }).click();
  await expect(page.getByText(/Te quedan 10 códigos/)).toBeVisible();
  await expectAccessible(page);
  await page.getByRole('button', { name: 'Cerrar sesión' }).click();

  await page.getByRole('link', { name: 'Ingresar' }).click();
  await page.getByRole('link', { name: '¿Olvidaste tu contraseña?' }).click();
  await expectAccessible(page);
  await page.getByLabel('Correo').fill(account);
  await page.getByRole('button', { name: 'Enviar enlace' }).click();
  await expect(page.getByText(/te enviamos un enlace/)).toBeVisible();

  let link = '';
  await expect(async () => {
    const search = await request.get(`${MAILBOX}/api/v1/search`, { params: { query: `to:${account} subject:Restablece` } });
    const { messages } = (await search.json()) as { messages: { ID: string }[] };
    const message = await request.get(`${MAILBOX}/api/v1/message/${messages[0]?.ID}`);
    link = /http\S+#token=\S+/.exec(((await message.json()) as { Text: string }).Text)?.[0] ?? '';
    expect(link).not.toBe('');
  }).toPass({ timeout: 10_000 });
  await page.goto(link);
  await expect(page).toHaveURL(/restablecer$/);
  await page.getByLabel('Contraseña nueva').fill(renewed);
  await page.getByLabel('Repite la contraseña').fill(renewed);
  await expectAccessible(page);
  await page.getByRole('button', { name: 'Cambiar contraseña' }).click();
  await expect(page.getByText(/Tu contraseña cambió/)).toBeVisible();

  await page.getByRole('main').getByRole('link', { name: 'Ingresar' }).click();
  await page.getByLabel('Correo').fill(account);
  await page.getByLabel('Contraseña').fill(renewed);
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByRole('heading', { name: 'Confirma que eres tú' })).toBeVisible();
  await expectAccessible(page);
  await page.getByLabel('Código', { exact: true }).fill(recoveryCode);
  await page.getByRole('button', { name: 'Continuar' }).click();
  await expect(page.getByRole('link', { name: 'Mis pedidos' })).toBeVisible();
  await page.getByRole('link', { name: 'Seguridad de la cuenta' }).click();
  await expect(page.getByText(/Te quedan 9 códigos/)).toBeVisible();
  await page.screenshot({ path: `${EVIDENCE}/10-segundo-factor.png` });
  assertNoErrors();
});

test('la administración crea y retira productos', async ({ page }) => {
  const assertNoErrors = failOnConsoleErrors(page);
  const name = `Prueba ${randomUUID().slice(0, 6)}`;
  await page.goto('/ingresar');
  await page.getByLabel('Correo').fill(process.env.ADMIN_EMAIL ?? 'admin@elcrack.test');
  await page.getByLabel('Contraseña').fill(readFileSync('../secrets/admin_password', 'utf8').trim());
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await page.getByRole('link', { name: 'Administrar' }).click();
  await page.getByRole('button', { name: 'Nuevo producto' }).click();
  await page.getByLabel('Nombre').fill(name);
  await page.getByLabel('Precio (USD)').fill('15.50');
  await page.getByLabel('Stock').fill('3');
  await page.getByLabel('Peso (g)').fill('200');
  await expectAccessible(page);
  await page.screenshot({ path: `${EVIDENCE}/08-administracion.png` });
  await page.getByRole('button', { name: 'Guardar producto' }).click();
  await expect(page.getByRole('button', { name: 'Guardar producto' })).toBeHidden();

  await page.goto(`/?name=${encodeURIComponent(name)}`);
  await expect(page.getByRole('link', { name })).toBeVisible();

  await page.getByRole('link', { name: 'Administrar' }).click();
  const retire = page.getByRole('button', { name: `Retirar ${name}` });
  await expect(page.getByText(/^1 de/)).toBeVisible();
  while (!(await retire.isVisible())) {
    await page.getByRole('button', { name: 'Siguiente' }).click();
    await page.waitForLoadState('networkidle');
  }
  await retire.click();
  await page.getByRole('button', { name: 'Sí, retirar' }).click();
  await expect(page.getByText(name)).toBeHidden();
  assertNoErrors();
});

test('se adapta a un teléfono sin desbordarse', async ({ browser }) => {
  const context = await browser.newContext({ viewport: { width: 375, height: 812 }, deviceScaleFactor: 2 });
  const page = await context.newPage();
  await page.goto('/');
  await expect(page.getByText(/^\d+ productos$/)).toBeVisible();
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(0);
  await page.screenshot({ path: `${EVIDENCE}/09-movil.png` });
  await context.close();
});
