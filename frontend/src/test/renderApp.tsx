import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router';
import { App } from '../app/App';
import { createStore } from '../app/store';
import { sessionStarted } from '../features/auth/authSlice';
import { itemAdded } from '../features/cart/cartSlice';
import type { Product } from '../shared/types';
import { session } from './server';

interface Options {
  as?: 'CUSTOMER' | 'ADMIN';
  cart?: Product[];
}

export function renderApp(path = '/', { as, cart = [] }: Options = {}) {
  const store = createStore();
  cart.forEach((product) => store.dispatch(itemAdded(product)));
  if (as) store.dispatch(sessionStarted(session(as)));
  render(
    <Provider store={store}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </Provider>,
  );
  return { store, user: userEvent.setup() };
}
