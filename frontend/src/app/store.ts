import { configureStore } from '@reduxjs/toolkit';
import { useDispatch, useSelector } from 'react-redux';
import { authReducer } from '../features/auth/authSlice';
import { cartReducer, loadCart, saveCart } from '../features/cart/cartSlice';
import { api } from '../shared/api';

export function createStore() {
  const store = configureStore({
    reducer: { auth: authReducer, cart: cartReducer, [api.reducerPath]: api.reducer },
    middleware: (defaults) => defaults().concat(api.middleware),
    preloadedState: { cart: loadCart() },
    // Las herramientas de desarrollo mostrarían el access token en producción.
    devTools: import.meta.env.DEV,
  });

  let previous = store.getState();
  store.subscribe(() => {
    const current = store.getState();
    if (current.cart !== previous.cart) saveCart(current.cart);
    const userChanged = current.auth.user?.id !== previous.auth.user?.id;
    const hadUser = previous.auth.user !== null;
    previous = current;
    // Al cambiar de cuenta no puede quedar en caché el historial de la anterior.
    if (userChanged && hadUser) store.dispatch(api.util.resetApiState());
  });
  return store;
}

export type AppStore = ReturnType<typeof createStore>;
export type RootState = ReturnType<AppStore['getState']>;
export const useAppSelector = useSelector.withTypes<RootState>();
export const useAppDispatch = useDispatch.withTypes<AppStore['dispatch']>();
