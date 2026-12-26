import { useCallback } from 'react';
import { useStore } from 'react-redux';
import { useAppDispatch, type RootState } from '../../app/store';
import { api } from '../../shared/api';
import { isNotFound } from '../../shared/errors';
import { isUnavailable, itemsRefreshed, type CartItem } from './cartSlice';

/** Lo que la persona aceptó pagar: si esto cambia, debe volver a confirmarlo. */
const agreement = (cart: CartItem[]) =>
  JSON.stringify(cart.map((item) => [item.productId, item.price, item.quantity, isUnavailable(item)]));

/**
 * Trae precio y disponibilidad actuales. El servidor siempre cobra el precio vigente, así que sin esto
 * la persona podría pagar un total distinto del que vio. Devuelve true si algo cambió.
 */
export function useCartRefresh() {
  const dispatch = useAppDispatch();
  const store = useStore<RootState>();
  return useCallback(async (): Promise<boolean> => {
    const results = await Promise.all(
      store.getState().cart.map(async ({ productId }) => {
        const { data, error } = await dispatch(
          api.endpoints.product.initiate(productId, { forceRefetch: true, subscribe: false }),
        );
        if (error) return isNotFound(error) ? { productId, product: null } : null;
        return data ? { productId, product: data } : null;
      }),
    );
    const before = agreement(store.getState().cart);
    dispatch(itemsRefreshed(results.filter((result) => result !== null)));
    return agreement(store.getState().cart) !== before;
  }, [dispatch, store]);
}
