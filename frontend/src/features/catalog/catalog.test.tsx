import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderApp } from '../../test/renderApp';
import { lamp, license, pageOf, problem, received, server } from '../../test/server';

test('lista productos y envía los filtros elegidos', async () => {
  const { user } = renderApp('/');
  expect(screen.getByText('Cargando productos…')).toBeInTheDocument();
  expect(await screen.findByText('2 productos')).toBeInTheDocument();

  await user.type(screen.getByLabelText('Nombre'), 'lámpara');
  await user.selectOptions(screen.getByLabelText('Categoría'), 'HOME');
  await user.type(screen.getByLabelText('Precio mínimo'), '10');
  await user.type(screen.getByLabelText('Precio máximo'), '99.90');
  await user.selectOptions(screen.getByLabelText('Ordenar por'), 'PRICE_ASC');
  await user.click(screen.getByRole('button', { name: 'Buscar' }));

  expect(await screen.findByText('1 producto')).toBeInTheDocument();
  expect(Object.fromEntries(new URLSearchParams(received.searches.at(-1)))).toEqual({
    name: 'lámpara',
    category: 'HOME',
    minPrice: '10',
    maxPrice: '99.90',
    sort: 'PRICE_ASC',
    page: '0',
  });
});

test('no busca con un rango de precio inválido', async () => {
  const { user } = renderApp('/');
  await screen.findByText('2 productos');
  await user.type(screen.getByLabelText('Precio mínimo'), '90');
  await user.type(screen.getByLabelText('Precio máximo'), '10');
  await user.click(screen.getByRole('button', { name: 'Buscar' }));
  expect(await screen.findByText('Debe ser mayor que el mínimo')).toBeInTheDocument();
  expect(received.searches).toHaveLength(1);
});

test('explica cuando no hay resultados y permite quitar filtros', async () => {
  const { user } = renderApp('/?name=zzz');
  await user.click(await screen.findByRole('button', { name: 'Quitar filtros' }));
  expect(await screen.findByText('2 productos')).toBeInTheDocument();
});

test('ofrece reintentar cuando la API falla', async () => {
  server.use(http.get('*/api/v1/products', () => HttpResponse.error(), { once: true }));
  const { user } = renderApp('/');
  expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos conectar');
  await user.click(screen.getByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByText('2 productos')).toBeInTheDocument();
});

test('navega entre páginas', async () => {
  server.use(
    http.get('*/api/v1/products', ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get('page'));
      return pageOf([page === 0 ? lamp : license], 2, page);
    }),
  );
  const { user } = renderApp('/');
  await user.click(await screen.findByRole('button', { name: 'Siguiente' }));
  expect(await screen.findByText('Bóveda personal')).toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: 'Anterior' }));
  expect(await screen.findByText('Lámpara Duna')).toBeInTheDocument();
});

test('agrega desde el detalle sin superar el inventario', async () => {
  const { user, store } = renderApp(`/productos/${lamp.id}`);
  const add = await screen.findByRole('button', { name: 'Agregar al carrito' });
  expect(screen.getByText('Últimas 2 unidades')).toBeInTheDocument();
  await user.click(add);
  await user.click(add);
  await waitFor(() => expect(add).toBeDisabled());
  expect(screen.getByRole('link', { name: 'Ver carrito (2)' })).toBeInTheDocument();
  expect(store.getState().cart[0]?.quantity).toBe(2);
});

test('muestra productos digitales, agotados e inexistentes', async () => {
  renderApp(`/productos/${license.id}`);
  expect(await screen.findByText('120 MB')).toBeInTheDocument();
  expect(screen.getByText('Descarga inmediata')).toBeInTheDocument();
});

test('bloquea la compra de un producto agotado', async () => {
  server.use(http.get('*/api/v1/products/:id', () => HttpResponse.json({ ...lamp, stock: 0 })));
  renderApp(`/productos/${lamp.id}`);
  expect(await screen.findByRole('button', { name: 'Agregar al carrito' })).toBeDisabled();
});

test('ofrece volver al catálogo si el producto no existe', async () => {
  renderApp('/productos/00000000-0000-4000-8000-000000000000');
  expect(await screen.findByText('Este producto no existe')).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Ver productos' })).toHaveAttribute('href', '/');
});

test('permite reintentar si falla la carga del detalle', async () => {
  server.use(http.get('*/api/v1/products/:id', () => HttpResponse.error(), { once: true }));
  const { user } = renderApp(`/productos/${lamp.id}`);
  await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
  expect(await screen.findByRole('heading', { name: 'Lámpara Duna' })).toBeInTheDocument();
});

test('al volver del detalle conserva los filtros y cada pantalla tiene título', async () => {
  const { user } = renderApp('/?name=duna');
  expect(document.title).toBe('Catálogo | elcrack');
  await user.click(await screen.findByRole('link', { name: 'Lámpara Duna' }));
  await waitFor(() => expect(document.title).toBe('Lámpara Duna | elcrack'));
  await user.click(await screen.findByRole('link', { name: 'Volver al catálogo' }));
  expect(await screen.findByText('1 producto')).toBeInTheDocument();
  expect(screen.getByLabelText('Nombre')).toHaveValue('duna');
});

test('un enlace con filtros inválidos ofrece quitarlos', async () => {
  server.use(http.get('*/api/v1/products', () => problem(400, 'La petición no es válida'), { once: true }));
  const { user } = renderApp('/?category=NADA');
  expect(await screen.findByText('Algún filtro no es válido')).toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: 'Quitar filtros' }));
  expect(await screen.findByText('2 productos')).toBeInTheDocument();
});

test('una página inexistente permite volver al inicio', async () => {
  server.use(
    http.get('*/api/v1/products', () => HttpResponse.json({ items: [], page: 9, size: 12, totalItems: 2, totalPages: 1 }), {
      once: true,
    }),
  );
  const { user } = renderApp('/?page=9');
  await user.click(await screen.findByRole('button', { name: 'Volver a la primera página' }));
  expect(await screen.findByText('2 productos')).toBeInTheDocument();
});

test('ruta desconocida', () => {
  renderApp('/nada');
  expect(screen.getByText('Esta página no existe')).toBeInTheDocument();
});
