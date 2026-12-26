import { Minus, Plus, Trash2 } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router';
import { useAppDispatch, useAppSelector } from '../../app/store';
import { formatPrice } from '../../shared/format';
import { EmptyState, Loading, buttonClass } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { SessionUnavailable } from '../auth/SessionUnavailable';
import { maxUnits } from '../catalog/availability';
import { CheckoutForm } from './CheckoutForm';
import { isUnavailable, itemRemoved, quantityChanged, selectCartTotal, type CartItem } from './cartSlice';
import { useCartRefresh } from './useCartRefresh';

const stepClass = 'grid size-11 place-items-center rounded-lg border border-line bg-white hover:border-pitch-600 disabled:opacity-40';

function CartLine({ item }: { item: CartItem }) {
  const dispatch = useAppDispatch();
  const change = (quantity: number) => dispatch(quantityChanged({ productId: item.productId, quantity }));
  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-3 py-5">
      <div className="min-w-40 flex-1">
        <Link to={`/productos/${item.productId}`} className="font-semibold hover:underline">
          {item.name}
        </Link>
        <p className="text-sm text-soft tabular-nums">{formatPrice(item.price)} c/u</p>
        {isUnavailable(item) && <p className="text-sm font-semibold text-red-700">Ya no está disponible. Elimínalo para continuar.</p>}
      </div>
      <div className="flex items-center gap-2">
        <button type="button" className={stepClass} aria-label={`Quitar una unidad de ${item.name}`} disabled={item.quantity === 1} onClick={() => change(item.quantity - 1)}>
          <Minus aria-hidden className="size-4" />
        </button>
        <span className="w-8 text-center font-semibold tabular-nums">{item.quantity}</span>
        <button type="button" className={stepClass} aria-label={`Agregar una unidad de ${item.name}`} disabled={item.quantity >= maxUnits(item.stock)} onClick={() => change(item.quantity + 1)}>
          <Plus aria-hidden className="size-4" />
        </button>
      </div>
      <span className="w-24 text-right font-bold tabular-nums">{formatPrice(item.price * item.quantity)}</span>
      <button type="button" className={buttonClass('danger')} aria-label={`Eliminar ${item.name}`} onClick={() => dispatch(itemRemoved(item.productId))}>
        <Trash2 aria-hidden className="size-4" />
      </button>
    </li>
  );
}

export function CartPage() {
  const cart = useAppSelector((state) => state.cart);
  const total = useAppSelector(selectCartTotal);
  const status = useAppSelector((state) => state.auth.status);
  const [updated, setUpdated] = useState(false);
  const refresh = useCartRefresh();
  useTitle('Tu carrito');

  const refreshCart = useCallback(async () => {
    const changed = await refresh();
    if (changed) setUpdated(true);
    return changed;
  }, [refresh]);
  useEffect(() => {
    void refreshCart();
  }, [refreshCart]);

  if (cart.length === 0) {
    return (
      <EmptyState title="Tu carrito está vacío">
        <Link to="/" className={buttonClass()}>
          Ver productos
        </Link>
      </EmptyState>
    );
  }

  return (
    <>
      <h1 className="text-3xl font-extrabold">Tu carrito</h1>
      {updated && (
        <p role="status" className="mt-5 rounded-lg bg-lime-kick/50 p-4 font-semibold text-pitch-950">
          Actualizamos tu carrito porque cambió un precio o la disponibilidad. Revisa el total antes de confirmar.
        </p>
      )}
      <div className="mt-6 grid items-start gap-8 lg:grid-cols-[1fr_24rem]">
        <ul className="divide-y divide-line border-y border-line">
          {cart.map((item) => (
            <CartLine key={item.productId} item={item} />
          ))}
        </ul>
        <section aria-label="Finalizar compra" className="rounded-2xl border border-line bg-white p-5">
          <p className="flex items-baseline justify-between border-b border-line pb-4 text-lg">
            <span>Total</span>
            <strong className="text-2xl tabular-nums">{formatPrice(total)}</strong>
          </p>
          {status === 'authenticated' ? (
            <CheckoutForm refreshCart={refreshCart} />
          ) : status === 'restoring' ? (
            <Loading label="Recuperando tu sesión…" />
          ) : status === 'unavailable' ? (
            <SessionUnavailable />
          ) : (
            <div className="pt-5">
              <p className="mb-4 text-soft">Ingresa para confirmar el pedido. Tu carrito se conserva.</p>
              <Link to="/ingresar" state={{ from: '/carrito' }} className={`${buttonClass()} w-full`}>
                Ingresar para comprar
              </Link>
            </div>
          )}
        </section>
      </div>
    </>
  );
}
