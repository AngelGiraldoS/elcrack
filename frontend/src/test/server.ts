import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import type { NewOrder, Order, Product, Session } from '../shared/types';

const API = '*/api/v1';

export const lamp: Product = {
  id: '11111111-1111-4111-8111-111111111111',
  type: 'PHYSICAL',
  name: 'Lámpara Duna',
  description: 'Luz cálida',
  category: 'HOME',
  price: 54.1,
  stock: 2,
  weightGrams: 1100,
  downloadSizeMb: null,
  version: 4,
};
export const license: Product = {
  id: '22222222-2222-4222-8222-222222222222',
  type: 'DIGITAL',
  name: 'Bóveda personal',
  description: 'Licencia anual',
  category: 'SOFTWARE',
  price: 35,
  stock: null,
  weightGrams: null,
  downloadSizeMb: 120,
  version: 0,
};

export const session = (role: 'CUSTOMER' | 'ADMIN' = 'CUSTOMER', accessToken = 'access-1'): Session => ({
  accessToken,
  expiresInSeconds: 600,
  user: { id: `user-${role}`, email: 'ana@example.com', fullName: 'Ana Pérez', role },
});

/** Lo que la API falsa recibió, para comprobar el contrato. */
export const received = {
  searches: [] as string[],
  orders: [] as { key: string | null; body: Omit<NewOrder, 'idempotencyKey'> }[],
  saved: [] as { method: string; body: unknown }[],
  deleted: [] as string[],
  csrf: [] as (string | null)[],
  account: [] as { path: string; body: unknown }[],
};
let orders: Order[] = [];

export function resetData() {
  orders = [];
  mfaEnabled = false;
  for (const list of Object.values(received)) list.length = 0;
}

export const problem = (status: number, detail: string, extra = {}) => HttpResponse.json({ status, detail, ...extra }, { status });
export const pageOf = <T>(items: T[], totalPages = 1, page = 0) =>
  HttpResponse.json({ items, page, size: 12, totalItems: items.length, totalPages });

const save = async ({ request }: { request: Request }) => {
  const body = (await request.json()) as Product;
  received.saved.push({ method: request.method, body });
  return HttpResponse.json({ ...body, id: lamp.id });
};

const ENROLLMENT = { secret: 'ABCDEFGH', uri: 'otpauth://totp/elcrack:ana?x=1' };
let mfaEnabled = false;
export const enableMfa = () => {
  mfaEnabled = true;
};

/** Registra la petición y responde. */
const account = (path: string, respond: () => Response) =>
  http.post(`${API}/auth/${path}`, async ({ request }) => {
    received.account.push({ path, body: await request.json() });
    return respond();
  });

export const server = setupServer(
  account('login/mfa', () => HttpResponse.json(session())),
  account('password/forgot', () => new HttpResponse(null, { status: 202 })),
  account('password/reset', () => new HttpResponse(null, { status: 204 })),
  account('mfa/setup', () => HttpResponse.json(ENROLLMENT)),
  account('mfa/confirm', () => {
    mfaEnabled = true;
    return HttpResponse.json({ recoveryCodes: ['AAAA-1111', 'BBBB-2222'] });
  }),
  account('mfa/disable', () => {
    mfaEnabled = false;
    return new HttpResponse(null, { status: 204 });
  }),
  http.get(`${API}/auth/mfa`, () => HttpResponse.json({ enabled: mfaEnabled, recoveryCodesLeft: mfaEnabled ? 1 : 0 })),
  http.get(`${API}/auth/csrf`, () => {
    document.cookie = 'XSRF-TOKEN=csrf-1';
    return new HttpResponse(null, { status: 204 });
  }),
  http.post(`${API}/auth/refresh`, ({ request }) => {
    received.csrf.push(request.headers.get('X-XSRF-TOKEN'));
    return HttpResponse.json(session('CUSTOMER', 'access-2'));
  }),
  http.post(`${API}/auth/logout`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/login`, () => HttpResponse.json(session())),
  http.post(`${API}/auth/register`, () => HttpResponse.json(session().user, { status: 201 })),
  http.get(`${API}/products`, ({ request }) => {
    const { search, searchParams } = new URL(request.url);
    received.searches.push(search);
    const name = searchParams.get('name')?.toLowerCase() ?? '';
    return pageOf([lamp, license].filter((product) => product.name.toLowerCase().includes(name)));
  }),
  http.get(`${API}/products/:id`, ({ params }) => {
    const found = [lamp, license].find((product) => product.id === params.id);
    return found ? HttpResponse.json(found) : problem(404, 'El producto no existe');
  }),
  http.post(`${API}/products`, save),
  http.put(`${API}/products/:id`, save),
  http.delete(`${API}/products/:id`, ({ params }) => {
    received.deleted.push(String(params.id));
    return new HttpResponse(null, { status: 204 });
  }),
  http.get(`${API}/orders`, ({ request }) =>
    request.headers.get('Authorization') ? pageOf(orders) : problem(401, 'Debes iniciar sesión'),
  ),
  http.post(`${API}/orders`, async ({ request }) => {
    const body = (await request.json()) as Omit<NewOrder, 'idempotencyKey'>;
    received.orders.push({ key: request.headers.get('Idempotency-Key'), body });
    const order: Order = {
      id: '33333333-3333-4333-8333-333333333333',
      createdAt: '2026-01-02T10:00:00Z',
      total: 108.2,
      items: [{ productId: lamp.id, productName: lamp.name, unitPrice: 54.1, quantity: 2, subtotal: 108.2 }],
      shippingAddress: body.shippingAddress,
    };
    orders = [order];
    return HttpResponse.json(order, { status: 201 });
  }),
);
