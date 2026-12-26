import { CircleCheck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { useOrdersQuery } from '../../shared/api';
import { errorMessage } from '../../shared/errors';
import { formatDate, formatPrice } from '../../shared/format';
import type { Order } from '../../shared/types';
import { EmptyState, ErrorNotice, Loading, Pagination, buttonClass } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';

function OrderCard({ order }: { order: Order }) {
  const { recipient, street, city } = order.shippingAddress;
  return (
    <article className="rounded-2xl border border-line bg-white p-5">
      <header className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-bold">
          <time dateTime={order.createdAt}>{formatDate(order.createdAt)}</time>
        </h2>
        <strong className="text-xl tabular-nums">{formatPrice(order.total)}</strong>
      </header>
      <ul className="mt-4 space-y-2 border-t border-line pt-4">
        {order.items.map((line) => (
          <li key={line.productId} className="flex justify-between gap-4">
            <span>
              {line.quantity} × {line.productName}
            </span>
            <span className="tabular-nums">{formatPrice(line.subtotal)}</span>
          </li>
        ))}
      </ul>
      <p className="mt-4 text-sm text-soft">
        Envío a {recipient}, {street}, {city}. Pedido {order.id.slice(0, 8)}
      </p>
    </article>
  );
}

export function OrdersPage() {
  const [page, setPage] = useState(0);
  const { data, error, refetch } = useOrdersQuery(page);
  const { state } = useLocation();
  const [placed] = useState((state as { placedOrderId?: string } | null)?.placedOrderId);
  const navigate = useNavigate();
  useTitle('Mis pedidos');
  useEffect(() => {
    // El historial del navegador guarda el estado: sin borrarlo, recargar anunciaría otra vez la compra.
    if (state) void navigate('/pedidos', { replace: true, state: null });
  }, [navigate, state]);

  return (
    <>
      <h1 className="text-3xl font-extrabold">Mis pedidos</h1>
      {placed && (
        <p role="status" className="mt-5 flex items-center gap-3 rounded-lg bg-lime-kick/50 p-4 font-semibold text-pitch-950">
          <CircleCheck aria-hidden className="size-5 shrink-0" />
          Pedido confirmado. Gracias por tu compra.
        </p>
      )}
      <div className="mt-6">
        {error ? (
          <ErrorNotice message={errorMessage(error)} onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading label="Cargando pedidos…" />
        ) : data.items.length === 0 ? (
          <EmptyState title="Todavía no tienes pedidos">
            <Link to="/" className={buttonClass()}>
              Ver productos
            </Link>
          </EmptyState>
        ) : (
          <>
            <ul className="space-y-4">
              {data.items.map((order) => (
                <li key={order.id}>
                  <OrderCard order={order} />
                </li>
              ))}
            </ul>
            <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
          </>
        )}
      </div>
    </>
  );
}
