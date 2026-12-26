import { createSelector, createSlice, type PayloadAction } from '@reduxjs/toolkit';
import { z } from 'zod';
import type { RootState } from '../../app/store';
import type { Product } from '../../shared/types';
import { MAX_PER_LINE, maxUnits } from '../catalog/availability';

export const CART_KEY = 'elcrack.cart';

const cartSchema = z.array(
  z.object({
    productId: z.uuid(),
    name: z.string(),
    /** Solo para mostrar: el precio que se cobra lo decide el servidor. */
    price: z.number().nonnegative(),
    stock: z.number().int().nullable(),
    quantity: z.number().int().min(1).max(MAX_PER_LINE),
  }),
);

export type CartItem = z.infer<typeof cartSchema>[number];

/** localStorage lo puede modificar cualquiera: se valida antes de usarlo. */
export function loadCart(): CartItem[] {
  try {
    return cartSchema.parse(JSON.parse(localStorage.getItem(CART_KEY) ?? '[]'));
  } catch {
    return [];
  }
}

export const saveCart = (cart: CartItem[]) => localStorage.setItem(CART_KEY, JSON.stringify(cart));

const slice = createSlice({
  name: 'cart',
  initialState: [] as CartItem[],
  reducers: {
    itemAdded(cart, { payload }: PayloadAction<Product>) {
      const { id: productId, name, price, stock } = payload;
      const existing = cart.find((item) => item.productId === productId);
      if (!existing) {
        if (maxUnits(stock) > 0) cart.push({ productId, name, price, stock, quantity: 1 });
        return;
      }
      Object.assign(existing, { name, price, stock });
      existing.quantity = Math.max(1, Math.min(existing.quantity + 1, maxUnits(stock)));
    },
    quantityChanged(cart, { payload }: PayloadAction<{ productId: string; quantity: number }>) {
      const item = cart.find((entry) => entry.productId === payload.productId);
      if (item) item.quantity = Math.max(1, Math.min(payload.quantity, maxUnits(item.stock)));
    },
    itemRemoved: (cart, { payload }: PayloadAction<string>) => cart.filter((item) => item.productId !== payload),
    cartCleared: () => [],
    cartReplaced: (_, { payload }: PayloadAction<CartItem[]>) => payload,
    /** Un producto retirado (null) queda sin unidades para que la persona lo vea y decida. */
    itemsRefreshed(cart, { payload }: PayloadAction<{ productId: string; product: Product | null }[]>) {
      for (const { productId, product } of payload) {
        const item = cart.find((entry) => entry.productId === productId);
        if (!item) continue;
        item.stock = product ? product.stock : 0;
        if (product) Object.assign(item, { name: product.name, price: product.price });
        if (maxUnits(item.stock) > 0) item.quantity = Math.min(item.quantity, maxUnits(item.stock));
      }
    },
  },
});

export const { itemAdded, quantityChanged, itemRemoved, cartCleared, cartReplaced, itemsRefreshed } = slice.actions;
export const cartReducer = slice.reducer;

const selectCart = (state: RootState) => state.cart;
export const selectCartCount = createSelector(selectCart, (cart) => cart.reduce((sum, item) => sum + item.quantity, 0));
export const isUnavailable = (item: CartItem) => maxUnits(item.stock) === 0;
/** Suma en centavos para evitar errores de coma flotante. */
export const selectCartTotal = createSelector(
  selectCart,
  (cart) => cart.reduce((sum, item) => sum + Math.round(item.price * 100) * item.quantity, 0) / 100,
);
