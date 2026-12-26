import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderApp } from '../../test/renderApp';
import { enableMfa, problem, received, server } from '../../test/server';

const PHRASE = 'caballo grapa bateria';

test('pide el enlace sin revelar si la cuenta existe', async () => {
  const { user } = renderApp('/ingresar');
  await user.click(await screen.findByRole('link', { name: '¿Olvidaste tu contraseña?' }));
  await user.type(screen.getByLabelText('Correo'), 'ana@example.com');
  await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
  expect(await screen.findByRole('status')).toHaveTextContent('Si hay una cuenta con ese correo');
  expect(received.account).toEqual([{ path: 'password/forgot', body: { email: 'ana@example.com' } }]);
});

test('cambia la contraseña con el enlace y cierra la sesión abierta', async () => {
  const { user, store } = renderApp('/restablecer#token=enlace-1', { as: 'CUSTOMER' });
  await user.type(await screen.findByLabelText('Contraseña nueva'), PHRASE);
  await user.type(screen.getByLabelText('Repite la contraseña'), 'distinta');
  await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
  expect(await screen.findByText('Las contraseñas no coinciden')).toBeInTheDocument();

  await user.clear(screen.getByLabelText('Repite la contraseña'));
  await user.type(screen.getByLabelText('Repite la contraseña'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
  expect(await screen.findByRole('status')).toHaveTextContent('Tu contraseña cambió');
  expect(received.account).toEqual([{ path: 'password/reset', body: { token: 'enlace-1', password: PHRASE } }]);
  await waitFor(() => expect(store.getState().auth.user).toBeNull());
  expect(JSON.stringify({ ...localStorage, ...sessionStorage })).not.toContain('enlace-1');
});

test('explica qué hacer con un enlace vencido o incompleto', async () => {
  server.use(http.post('*/api/v1/auth/password/reset', () => problem(422, 'El enlace ya no sirve; pide uno nuevo')));
  const { user } = renderApp('/restablecer#token=viejo');
  await user.type(await screen.findByLabelText('Contraseña nueva'), PHRASE);
  await user.type(screen.getByLabelText('Repite la contraseña'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('El enlace ya no sirve');
  expect(screen.getByRole('link', { name: 'Pedir otro enlace' })).toBeInTheDocument();
});

test('un enlace sin token ofrece pedir otro', async () => {
  renderApp('/restablecer');
  expect(await screen.findByRole('link', { name: 'Pedir uno nuevo' })).toBeInTheDocument();
});

test('con segundo factor no hay sesión hasta escribir el código', async () => {
  server.use(
    http.post('*/api/v1/auth/login', () => HttpResponse.json({ mfaToken: 'paso-2' })),
    http.post('*/api/v1/auth/login/mfa', () => problem(401, 'El código no es válido'), { once: true }),
  );
  const { user, store } = renderApp('/pedidos');
  const enterPassword = async () => {
    await user.type(await screen.findByLabelText('Correo'), 'ana@example.com');
    await user.type(screen.getByLabelText('Contraseña'), PHRASE);
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));
  };
  await enterPassword();
  await user.type(await screen.findByLabelText('Código'), '000000');
  expect(store.getState().auth.status).toBe('anonymous');
  await user.click(screen.getByRole('button', { name: 'Continuar' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('El código no es válido');

  await user.click(screen.getByRole('button', { name: 'Empezar de nuevo' }));
  await enterPassword();
  await user.type(await screen.findByLabelText('Código'), '123456');
  await user.click(screen.getByRole('button', { name: 'Continuar' }));
  expect(await screen.findByRole('heading', { name: 'Mis pedidos' })).toBeInTheDocument();
  expect(received.account).toEqual([{ path: 'login/mfa', body: { mfaToken: 'paso-2', code: '123456' } }]);
});

test('activa el segundo factor y muestra los códigos de respaldo una vez', async () => {
  const { user } = renderApp('/', { as: 'CUSTOMER' });
  await user.click(await screen.findByRole('link', { name: 'Seguridad de la cuenta' }));
  await user.type(await screen.findByLabelText('Contraseña actual'), PHRASE);
  await user.click(screen.getByRole('button', { name: 'Activar segundo factor' }));
  expect(await screen.findByRole('img', { name: /Código QR/ })).toBeInTheDocument();
  expect(screen.getByText('ABCDEFGH')).toBeInTheDocument();
  await user.type(screen.getByLabelText('Código'), '123456');
  await user.click(screen.getByRole('button', { name: 'Confirmar' }));

  expect(await screen.findByRole('list', { name: 'Códigos de respaldo' })).toHaveTextContent('AAAA-1111');
  await user.click(screen.getByRole('button', { name: 'Ya los guardé' }));
  expect(await screen.findByText(/Te queda 1 código/)).toBeInTheDocument();
  expect(screen.queryByText('AAAA-1111')).not.toBeInTheDocument();
});

test('desactiva el segundo factor con contraseña y código', async () => {
  enableMfa();
  const { user } = renderApp('/cuenta/seguridad', { as: 'CUSTOMER' });
  await user.type(await screen.findByLabelText('Contraseña actual'), PHRASE);
  await user.type(screen.getByLabelText('Código'), 'AAAA-1111');
  await user.click(screen.getByRole('button', { name: 'Desactivar segundo factor' }));
  expect(await screen.findByRole('button', { name: 'Activar segundo factor' })).toBeInTheDocument();
});

test('permite reintentar si no se puede consultar la cuenta', async () => {
  server.use(http.get('*/api/v1/auth/mfa', () => problem(503, 'caído'), { once: true }));
  const { user } = renderApp('/cuenta/seguridad', { as: 'CUSTOMER' });
  await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByLabelText('Contraseña actual')).toBeInTheDocument();
});
