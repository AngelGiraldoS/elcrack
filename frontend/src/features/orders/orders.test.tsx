import { screen } from '@testing-library/react';
import { http } from 'msw';
import { expect, test } from 'vitest';
import { renderApp } from '../../test/renderApp';
import { problem, server } from '../../test/server';

test('permite reintentar si el historial falla', async () => {
  server.use(http.get('*/api/v1/orders', () => problem(500, 'Ocurrió un error inesperado'), { once: true }));
  const { user } = renderApp('/pedidos', { as: 'CUSTOMER' });
  expect(await screen.findByRole('alert')).toHaveTextContent('Ocurrió un error inesperado');
  await user.click(screen.getByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByText('Todavía no tienes pedidos')).toBeInTheDocument();
});
