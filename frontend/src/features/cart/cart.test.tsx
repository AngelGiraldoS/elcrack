import { act, screen, waitFor } from '@testing-library/react';
import type { UserEvent } from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { expect, test } from 'vitest';
import { renderApp } from '../../test/renderApp';
import { lamp, license, problem, received, server } from '../../test/server';
import { cartReducer, itemAdded, itemsRefreshed, loadCart, quantityChanged, selectCartTotal } from './cartSlice';

async function fillAddress(user: UserEvent) {
  await user.type(await screen.findByLabelText('Dirección'), 'Calle 1');
  await user.type(screen.getByLabelText('Ciudad'), 'Bogotá');
  await user.type(screen.getByLabelText('Código postal'), '110111');
}

test('cambia cantidades, elimina y recuerda el carrito', async () => {
  const { user, store } = renderApp('/carrito', { cart: [lamp, license] });
  await user.click(screen.getByRole('button', { name: 'Agregar una unidad de Lámpara Duna' }));
  expect(screen.getByRole('button', { name: 'Agregar una unidad de Lámpara Duna' })).toBeDisabled();
  expect(selectCartTotal(store.getState())).toBe(143.2);
  expect(loadCart()).toHaveLength(2);

  await user.click(screen.getByRole('button', { name: 'Quitar una unidad de Lámpara Duna' }));
  await user.click(screen.getByRole('button', { name: 'Eliminar Lámpara Duna' }));
  await user.click(screen.getByRole('button', { name: 'Eliminar Bóveda personal' }));
  expect(screen.getByText('Tu carrito está vacío')).toBeInTheDocument();
});

test('un visitante debe ingresar antes de comprar', async () => {
  renderApp('/carrito', { cart: [lamp] });
  expect(await screen.findByRole('link', { name: 'Ingresar para comprar' })).toHaveAttribute('href', '/ingresar');
});

test('confirma el pedido sin enviar precios y vacía el carrito', async () => {
  const { user, store } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp, lamp] });
  await user.click(await screen.findByRole('button', { name: 'Confirmar pedido' }));
  expect(await screen.findByText('Escribe la dirección')).toBeInTheDocument();

  await fillAddress(user);
  await user.click(screen.getByRole('button', { name: 'Confirmar pedido' }));

  expect(await screen.findByText(/Pedido confirmado/)).toBeInTheDocument();
  expect(await screen.findByText('2 × Lámpara Duna')).toBeInTheDocument();
  expect(received.orders[0]?.body.items).toEqual([{ productId: lamp.id, quantity: 2 }]);
  await waitFor(() => expect(store.getState().cart).toEqual([]));
});

test('reintentar tras un corte usa la misma clave de idempotencia', async () => {
  const keys: (string | null)[] = [];
  server.use(
    http.post(
      '*/api/v1/orders',
      ({ request }) => {
        keys.push(request.headers.get('Idempotency-Key'));
        return HttpResponse.error();
      },
      { once: true },
    ),
  );
  const { user } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp] });
  await fillAddress(user);
  await user.click(screen.getByRole('button', { name: 'Confirmar pedido' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos conectar');
  await user.click(screen.getByRole('button', { name: 'Confirmar pedido' }));
  await screen.findByText(/Pedido confirmado/);
  expect(keys[0]).toMatch(/^[0-9a-f-]{36}$/);
  expect(received.orders[0]?.key).toBe(keys[0]);
});

test('muestra la falta de inventario y conserva el carrito', async () => {
  server.use(http.post('*/api/v1/orders', () => problem(409, 'No hay unidades suficientes')));
  const { user, store } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp] });
  await fillAddress(user);
  await user.click(screen.getByRole('button', { name: 'Confirmar pedido' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('No hay unidades suficientes');
  expect(store.getState().cart).toHaveLength(1);
});

const confirm = { name: 'Confirmar pedido' };

test('no cobra un precio distinto del que se mostró', async () => {
  const { user } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp] });
  await fillAddress(user);
  server.use(http.get('*/api/v1/products/:id', () => HttpResponse.json({ ...lamp, price: 60 })));
  await user.click(screen.getByRole('button', confirm));
  expect(await screen.findByText(/Actualizamos tu carrito/)).toBeInTheDocument();
  expect(received.orders).toHaveLength(0);

  await user.click(screen.getByRole('button', confirm));
  await screen.findByText(/Pedido confirmado/);
  expect(received.orders).toHaveLength(1);
});

test('señala un producto retirado y bloquea la compra hasta eliminarlo', async () => {
  server.use(
    http.get('*/api/v1/products/:id', ({ params }) =>
      params.id === lamp.id ? problem(404, 'El producto no existe') : HttpResponse.json(license),
    ),
  );
  const { user } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp, license] });
  expect(await screen.findByText(/Ya no está disponible/)).toBeInTheDocument();
  expect(screen.getByRole('button', confirm)).toBeDisabled();
  await user.click(screen.getByRole('button', { name: 'Eliminar Lámpara Duna' }));
  expect(screen.getByRole('button', confirm)).toBeEnabled();
});

test('un reintento incierto no cambia el pedido aunque el stock haya bajado', async () => {
  const { user } = renderApp('/carrito', { as: 'CUSTOMER', cart: [lamp, lamp] });
  await fillAddress(user);
  // El servidor creó el pedido, pero la respuesta se perdió.
  server.use(http.post('*/api/v1/orders', () => HttpResponse.error(), { once: true }));
  await user.click(screen.getByRole('button', confirm));
  await screen.findByRole('alert');
  server.use(http.get('*/api/v1/products/:id', () => HttpResponse.json({ ...lamp, stock: 0 })));
  await user.click(screen.getByRole('button', confirm));
  await screen.findByText(/Pedido confirmado/);
  expect(received.orders[0]?.body.items).toEqual([{ productId: lamp.id, quantity: 2 }]);
});

test('conserva el carrito si no puede consultar el catálogo', async () => {
  server.use(http.get('*/api/v1/products/:id', () => HttpResponse.error()));
  const { store } = renderApp('/carrito', { cart: [lamp] });
  await screen.findByRole('link', { name: 'Ingresar para comprar' });
  expect(store.getState().cart[0]).toMatchObject({ price: 54.1, stock: 2 });
});

test('adopta el carrito que cambió en otra pestaña', () => {
  const { store } = renderApp('/', { cart: [lamp] });
  localStorage.setItem('elcrack.cart', '[]');
  act(() => window.dispatchEvent(new StorageEvent('storage', { key: 'elcrack.cart', newValue: '[]' })));
  expect(store.getState().cart).toEqual([]);
});

test('descarta un carrito manipulado en localStorage', () => {
  localStorage.setItem('elcrack.cart', '[{"productId":"x","quantity":-5}]');
  expect(loadCart()).toEqual([]);
  localStorage.setItem('elcrack.cart', '{roto');
  expect(loadCart()).toEqual([]);
});

test('respeta los límites del carrito', () => {
  expect(cartReducer([], itemAdded({ ...lamp, stock: 0 }))).toEqual([]);
  const cart = cartReducer([], itemAdded(license));
  expect(cartReducer(cart, quantityChanged({ productId: license.id, quantity: 500 }))[0]?.quantity).toBe(99);
  expect(cartReducer(cart, quantityChanged({ productId: 'otro', quantity: 2 }))).toEqual(cart);
  expect(cartReducer(cart, itemsRefreshed([{ productId: 'otro', product: null }]))).toEqual(cart);
});
