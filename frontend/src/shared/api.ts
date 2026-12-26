import { createApi, fetchBaseQuery, type BaseQueryFn, type FetchArgs, type FetchBaseQueryError } from '@reduxjs/toolkit/query/react';
import { sessionEnded, sessionStarted } from '../features/auth/authSlice';
import { refreshSession } from '../features/auth/refreshSession';
import type { RootState } from '../app/store';
import type { MfaChallenge, MfaEnrollment, MfaStatus, NewOrder, Order, Page, Product, ProductInput, ProductSearch, Session, User } from './types';

const rawQuery = fetchBaseQuery({
  baseUrl: `${window.location.origin}/api/v1`,
  prepareHeaders: (headers, { getState }) => {
    const { accessToken } = (getState() as RootState).auth;
    if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`);
    return headers;
  },
});

/** Si el access token venció, rota la sesión una vez y repite la petición original. */
const queryWithRefresh: BaseQueryFn<string | FetchArgs, unknown, FetchBaseQueryError> = async (args, api, extra) => {
  const currentToken = () => (api.getState() as RootState).auth.accessToken;
  const usedToken = currentToken();
  const result = await rawQuery(args, api, extra);
  if (result.error?.status !== 401 || !usedToken) return result;
  // Otra petición ya renovó la sesión mientras esta esperaba: basta con repetir.
  if (currentToken() && currentToken() !== usedToken) return rawQuery(args, api, extra);

  const session = await refreshSession();
  if (session === 'unavailable') return { error: { status: 'FETCH_ERROR', error: 'refresh' } };
  if (session === 'ended') {
    api.dispatch(sessionEnded());
    return result;
  }
  api.dispatch(sessionStarted(session));
  return rawQuery(args, api, extra);
};

/** Quita filtros vacíos para que la URL solo lleve lo que la persona eligió. */
const withoutEmpty = (search: ProductSearch) =>
  Object.fromEntries(Object.entries(search).filter(([, value]) => value !== undefined && value !== ''));

export const api = createApi({
  baseQuery: queryWithRefresh,
  tagTypes: ['Product', 'Order', 'Mfa'],
  endpoints: (build) => ({
    login: build.mutation<Session | MfaChallenge, { email: string; password: string }>({
      query: (body) => ({ url: '/auth/login', method: 'POST', body }),
    }),
    completeLogin: build.mutation<Session, { mfaToken: string; code: string }>({
      query: (body) => ({ url: '/auth/login/mfa', method: 'POST', body }),
    }),
    forgotPassword: build.mutation<undefined, { email: string }>({
      query: (body) => ({ url: '/auth/password/forgot', method: 'POST', body }),
    }),
    resetPassword: build.mutation<undefined, { token: string; password: string }>({
      query: (body) => ({ url: '/auth/password/reset', method: 'POST', body }),
    }),
    mfaStatus: build.query<MfaStatus, undefined>({
      query: () => '/auth/mfa',
      providesTags: ['Mfa'],
    }),
    setupMfa: build.mutation<MfaEnrollment, { password: string }>({
      query: (body) => ({ url: '/auth/mfa/setup', method: 'POST', body }),
    }),
    confirmMfa: build.mutation<{ recoveryCodes: string[] }, { code: string }>({
      query: (body) => ({ url: '/auth/mfa/confirm', method: 'POST', body }),
      invalidatesTags: ['Mfa'],
    }),
    disableMfa: build.mutation<undefined, { password: string; code: string }>({
      query: (body) => ({ url: '/auth/mfa/disable', method: 'POST', body }),
      invalidatesTags: ['Mfa'],
    }),
    register: build.mutation<User, { email: string; fullName: string; password: string }>({
      query: (body) => ({ url: '/auth/register', method: 'POST', body }),
    }),
    products: build.query<Page<Product>, ProductSearch>({
      query: (search) => ({ url: '/products', params: withoutEmpty(search) }),
      providesTags: ['Product'],
    }),
    product: build.query<Product, string>({
      query: (id) => `/products/${encodeURIComponent(id)}`,
      providesTags: ['Product'],
    }),
    saveProduct: build.mutation<Product, { id?: string; data: ProductInput }>({
      query: ({ id, data }) => ({
        url: id ? `/products/${encodeURIComponent(id)}` : '/products',
        method: id ? 'PUT' : 'POST',
        body: data,
      }),
      invalidatesTags: ['Product'],
    }),
    deleteProduct: build.mutation<undefined, string>({
      query: (id) => ({ url: `/products/${encodeURIComponent(id)}`, method: 'DELETE' }),
      invalidatesTags: ['Product'],
    }),
    orders: build.query<Page<Order>, number>({
      query: (page) => ({ url: '/orders', params: { page } }),
      providesTags: ['Order'],
    }),
    placeOrder: build.mutation<Order, NewOrder>({
      query: ({ idempotencyKey, ...body }) => ({
        url: '/orders',
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body,
      }),
      invalidatesTags: (order) => (order ? ['Order', 'Product'] : ['Product']),
    }),
  }),
});

export const {
  useLoginMutation,
  useCompleteLoginMutation,
  useForgotPasswordMutation,
  useResetPasswordMutation,
  useMfaStatusQuery,
  useSetupMfaMutation,
  useConfirmMfaMutation,
  useDisableMfaMutation,
  useRegisterMutation,
  useProductsQuery,
  useProductQuery,
  useSaveProductMutation,
  useDeleteProductMutation,
  useOrdersQuery,
  usePlaceOrderMutation,
} = api;
