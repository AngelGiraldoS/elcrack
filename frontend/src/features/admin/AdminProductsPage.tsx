import { useState } from 'react';
import { useDeleteProductMutation, useProductsQuery } from '../../shared/api';
import { errorMessage } from '../../shared/errors';
import { CATEGORY_LABELS, formatPrice } from '../../shared/format';
import type { Product } from '../../shared/types';
import { Button, ErrorNotice, Loading, Pagination } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { availability } from '../catalog/availability';
import { ProductForm } from './ProductForm';

function ProductRow({ product, onEdit }: { product: Product; onEdit: () => void }) {
  const [remove, { isLoading, error }] = useDeleteProductMutation();
  const [confirming, setConfirming] = useState(false);
  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 py-4">
      <div className="min-w-48 flex-1">
        <p className="font-semibold">{product.name}</p>
        <p className="text-sm text-soft">
          {CATEGORY_LABELS[product.category]}, {availability(product).toLowerCase()}
          {product.stock !== null && ` (${product.stock})`}
        </p>
      </div>
      <span className="font-bold tabular-nums">{formatPrice(product.price)}</span>
      {confirming ? (
        <div className="flex gap-2">
          <Button variant="danger" busy={isLoading} onClick={() => void remove(product.id)}>
            Sí, retirar
          </Button>
          <Button variant="secondary" onClick={() => setConfirming(false)}>
            Conservar
          </Button>
        </div>
      ) : (
        <div className="flex gap-2">
          <Button variant="secondary" aria-label={`Editar ${product.name}`} onClick={onEdit}>
            Editar
          </Button>
          <Button variant="danger" aria-label={`Retirar ${product.name}`} onClick={() => setConfirming(true)}>
            Retirar
          </Button>
        </div>
      )}
      {error && (
        <div className="w-full">
          <ErrorNotice message={errorMessage(error)} />
        </div>
      )}
    </li>
  );
}

export function AdminProductsPage() {
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Product | 'new' | null>(null);
  const { data, error, refetch } = useProductsQuery({ page, sort: 'NAME' });
  useTitle('Administrar productos');
  // Al retirar el último producto de la última página, esa página deja de existir.
  if (data && page > 0 && page >= data.totalPages) setPage(Math.max(0, data.totalPages - 1));

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-3xl font-extrabold">Administrar productos</h1>
        <Button onClick={() => setEditing('new')}>Nuevo producto</Button>
      </div>
      {editing && (
        <ProductForm
          key={editing === 'new' ? 'new' : editing.id}
          product={editing === 'new' ? undefined : editing}
          onDone={() => setEditing(null)}
        />
      )}
      <div className="mt-6">
        {error ? (
          <ErrorNotice message={errorMessage(error)} onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading label="Cargando productos…" />
        ) : (
          <>
            <ul className="divide-y divide-line border-y border-line">
              {data.items.map((product) => (
                <ProductRow key={product.id} product={product} onEdit={() => setEditing(product)} />
              ))}
            </ul>
            <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
          </>
        )}
      </div>
    </>
  );
}
