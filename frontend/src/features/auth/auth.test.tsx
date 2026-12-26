import { act, screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { api } from '../../shared/api';
import { renderApp } from '../../test/renderApp';
import { problem, received, server, session } from '../../test/server';
import { rememberSession } from './refreshSession';

const PHRASE = 'caballo grapa bateria';

test('ingresa, vuelve a la página pedida y no guarda tokens en el navegador', async () => {
  const { user, store } = renderApp('/pedidos');
  await user.type(await screen.findByLabelText('Correo'), 'ana@example.com');
  await user.type(screen.getByLabelText('Contraseña'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Ingresar' }));

  expect(await screen.findByRole('heading', { name: 'Mis pedidos' })).toBeInTheDocument();
  expect(store.getState().auth.accessToken).toBe('access-1');
  expect(JSON.stringify({ ...localStorage, ...sessionStorage })).not.toContain('access-1');
});

test('valida el formulario antes de llamar a la API y muestra el rechazo', async () => {
  server.use(http.post('*/api/v1/auth/login', () => problem(401, 'Correo o contraseña incorrectos')));
  const { user } = renderApp('/ingresar');
  await user.click(screen.getByRole('button', { name: 'Ingresar' }));
  expect(await screen.findByText('Escribe un correo válido')).toBeInTheDocument();
  expect(screen.getByLabelText('Correo')).toHaveAttribute('aria-invalid', 'true');

  await user.type(screen.getByLabelText('Correo'), 'ana@example.com');
  await user.type(screen.getByLabelText('Contraseña'), 'otra');
  await user.click(screen.getByRole('button', { name: 'Ingresar' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos');
});

test('registra, inicia sesión y muestra errores por campo del servidor', async () => {
  const { user, store } = renderApp('/registro');
  await user.type(screen.getByLabelText('Nombre completo'), 'Ana Pérez');
  await user.type(screen.getByLabelText('Correo'), 'ana@example.com');
  await user.type(screen.getByLabelText('Contraseña'), PHRASE);
  await user.type(screen.getByLabelText('Repite la contraseña'), 'distinta');
  await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
  expect(await screen.findByText('Las contraseñas no coinciden')).toBeInTheDocument();

  server.use(http.post('*/api/v1/auth/register', () => problem(400, 'x', { errors: { email: 'no permitido' } }), { once: true }));
  await user.clear(screen.getByLabelText('Repite la contraseña'));
  await user.type(screen.getByLabelText('Repite la contraseña'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('email: no permitido');

  await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
  await waitFor(() => expect(store.getState().auth.status).toBe('authenticated'));
});

test('recupera la sesión al recargar usando la cookie y el token CSRF', async () => {
  rememberSession();
  const { store } = renderApp('/');
  await waitFor(() => expect(store.getState().auth.accessToken).toBe('access-2'));
  expect(received.csrf).toEqual(['csrf-1']);
});

test.each([
  ['no responde', () => HttpResponse.error()],
  ['está saturado', () => problem(429, 'espera')],
])('ofrece reintentar si el servidor %s al recuperar la sesión', async (_, response) => {
  rememberSession();
  server.use(http.post('*/api/v1/auth/refresh', response, { once: true }));
  const { user } = renderApp('/pedidos');
  await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByRole('heading', { name: 'Mis pedidos' })).toBeInTheDocument();
});

test('un fallo temporal al renovar no cierra la sesión', async () => {
  server.use(
    http.get('*/api/v1/orders', () => problem(401, 'vencido'), { once: true }),
    http.post('*/api/v1/auth/refresh', () => problem(503, 'caído'), { once: true }),
  );
  const { user, store } = renderApp('/pedidos', { as: 'CUSTOMER' });
  expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos conectar');
  expect(store.getState().auth.status).toBe('authenticated');
  await user.click(screen.getByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByText('Todavía no tienes pedidos')).toBeInTheDocument();
});

test('otra pestaña cierra o inicia la sesión', async () => {
  const { store } = renderApp('/', { as: 'CUSTOMER' });
  const fromOtherTab = (newValue: string | null) =>
    act(() => window.dispatchEvent(new StorageEvent('storage', { key: 'elcrack.had-session', newValue })));
  fromOtherTab(null);
  expect(store.getState().auth.status).toBe('anonymous');
  rememberSession();
  fromOtherTab('1');
  await waitFor(() => expect(store.getState().auth.status).toBe('authenticated'));
});

test('aclara que la cuenta existe si falla el primer ingreso', async () => {
  server.use(http.post('*/api/v1/auth/login', () => problem(429, 'espera')));
  const { user } = renderApp('/registro');
  await user.type(screen.getByLabelText('Nombre completo'), 'Ana Pérez');
  await user.type(screen.getByLabelText('Correo'), 'ana@example.com');
  await user.type(screen.getByLabelText('Contraseña'), PHRASE);
  await user.type(screen.getByLabelText('Repite la contraseña'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('Tu cuenta quedó creada');
});

test('queda como visitante si el servidor rechaza la sesión', async () => {
  rememberSession();
  server.use(http.post('*/api/v1/auth/refresh', () => problem(401, 'vencida')));
  const { store } = renderApp('/');
  await waitFor(() => expect(store.getState().auth.status).toBe('anonymous'));
});

test('renueva una sola vez el token vencido aunque fallen varias peticiones', async () => {
  server.use(
    http.get('*/api/v1/orders', ({ request }) =>
      request.headers.get('Authorization') === 'Bearer access-2'
        ? HttpResponse.json({ items: [], page: 0, size: 10, totalItems: 0, totalPages: 0 })
        : problem(401, 'vencido'),
    ),
  );
  const { store } = renderApp('/pedidos', { as: 'CUSTOMER' });
  await act(() => store.dispatch(api.endpoints.orders.initiate(1)));
  expect(await screen.findByText('Todavía no tienes pedidos')).toBeInTheDocument();
  expect(received.csrf).toHaveLength(1);
});

test('si la renovación falla, pide ingresar de nuevo', async () => {
  server.use(
    http.get('*/api/v1/orders', () => problem(401, 'vencido')),
    http.post('*/api/v1/auth/refresh', () => problem(401, 'revocada')),
  );
  renderApp('/pedidos', { as: 'CUSTOMER' });
  expect(await screen.findByRole('heading', { name: 'Ingresa a tu cuenta' })).toBeInTheDocument();
});

test.each([
  ['con conexión', () => new HttpResponse(null, { status: 204 })],
  ['sin conexión', () => HttpResponse.error()],
])('cierra la sesión %s', async (_, response) => {
  server.use(http.post('*/api/v1/auth/logout', response));
  const { user, store } = renderApp('/pedidos', { as: 'CUSTOMER' });
  await user.click(await screen.findByRole('button', { name: 'Cerrar sesión' }));
  await waitFor(() => expect(store.getState().auth.user).toBeNull());
  expect(store.getState().auth.accessToken).not.toBe(session().accessToken);
  expect(await screen.findByRole('heading', { name: 'Equípate como un crack' })).toBeInTheDocument();
});

test('un cliente no entra a la administración', async () => {
  renderApp('/admin/productos', { as: 'CUSTOMER' });
  expect(await screen.findByText('Esta sección es solo para administradores.')).toBeInTheDocument();
});
