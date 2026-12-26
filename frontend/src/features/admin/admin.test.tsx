import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderApp } from '../../test/renderApp';
import { lamp, pageOf, problem, received, server } from '../../test/server';

test('crea un producto digital solo con sus atributos', async () => {
  const { user } = renderApp('/admin/productos', { as: 'ADMIN' });
  await user.click(await screen.findByRole('button', { name: 'Nuevo producto' }));
  await user.selectOptions(screen.getByLabelText('Tipo'), 'DIGITAL');
  await user.click(screen.getByRole('button', { name: 'Guardar producto' }));
  expect(await screen.findByText('Escribe el nombre')).toBeInTheDocument();

  await user.type(screen.getByLabelText('Nombre'), 'Curso');
  await user.type(screen.getByLabelText('Precio (USD)'), '12.50');
  await user.type(screen.getByLabelText('Tamaño de descarga (MB)'), '300');
  await user.click(screen.getByRole('button', { name: 'Guardar producto' }));

  await waitFor(() => expect(received.saved).toHaveLength(1));
  expect(received.saved[0]).toMatchObject({
    method: 'POST',
    body: { type: 'DIGITAL', name: 'Curso', price: 12.5, stock: null, weightGrams: null, downloadSizeMb: 300 },
  });
});

test('edita un producto y muestra el error del servidor', async () => {
  server.use(http.put('*/api/v1/products/:id', () => problem(422, 'Precio inválido'), { once: true }));
  const { user } = renderApp('/admin/productos', { as: 'ADMIN' });
  await user.click(await screen.findByRole('button', { name: 'Editar Lámpara Duna' }));
  await user.clear(screen.getByLabelText('Stock'));
  await user.type(screen.getByLabelText('Stock'), '8');
  await user.click(screen.getByRole('button', { name: 'Guardar producto' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('Precio inválido');

  await user.click(screen.getByRole('button', { name: 'Guardar producto' }));
  await waitFor(() => expect(received.saved[0]).toMatchObject({ method: 'PUT', body: { stock: 8, weightGrams: 1100, version: 4 } }));
  await waitFor(() => expect(screen.queryByRole('button', { name: 'Guardar producto' })).not.toBeInTheDocument());
});

test('pide confirmación antes de retirar', async () => {
  const { user } = renderApp('/admin/productos', { as: 'ADMIN' });
  const row = (await screen.findByText('Lámpara Duna')).closest('li') as HTMLElement;
  await user.click(within(row).getByRole('button', { name: 'Retirar Lámpara Duna' }));
  await user.click(within(row).getByRole('button', { name: 'Conservar' }));
  expect(received.deleted).toEqual([]);

  await user.click(within(row).getByRole('button', { name: 'Retirar Lámpara Duna' }));
  await user.click(within(row).getByRole('button', { name: 'Sí, retirar' }));
  await waitFor(() => expect(received.deleted).toEqual([lamp.id]));
});

test('retrocede si la última página desaparece', async () => {
  let pages = 2;
  server.use(
    http.get('*/api/v1/products', ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get('page'));
      return pageOf(page < pages ? [lamp] : [], pages, page);
    }),
    http.delete('*/api/v1/products/:id', () => {
      pages = 1;
      return new HttpResponse(null, { status: 204 });
    }),
  );
  const { user } = renderApp('/admin/productos', { as: 'ADMIN' });
  await user.click(await screen.findByRole('button', { name: 'Siguiente' }));
  await screen.findByText('2 de 2');
  await user.click(screen.getByRole('button', { name: 'Retirar Lámpara Duna' }));
  await user.click(screen.getByRole('button', { name: 'Sí, retirar' }));
  await waitFor(() => expect(screen.queryByText(/ de 2/)).not.toBeInTheDocument());
  expect(await screen.findByText('Lámpara Duna')).toBeInTheDocument();
});

test('informa los fallos al cargar y al retirar', async () => {
  server.use(
    http.get('*/api/v1/products', () => HttpResponse.error(), { once: true }),
    http.delete('*/api/v1/products/:id', () => problem(404, 'El producto no existe')),
  );
  const { user } = renderApp('/admin/productos', { as: 'ADMIN' });
  await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
  await user.click(await screen.findByRole('button', { name: 'Retirar Lámpara Duna' }));
  await user.click(screen.getByRole('button', { name: 'Sí, retirar' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('El producto no existe');
});
