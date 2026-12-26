import { ArrowLeft } from 'lucide-react';
import { Link, useLocation, useParams } from 'react-router';
import { useAppDispatch, useAppSelector } from '../../app/store';
import { useProductQuery } from '../../shared/api';
import { errorMessage, isNotFound } from '../../shared/errors';
import { CATEGORY_LABELS, formatPrice } from '../../shared/format';
import { Button, EmptyState, ErrorNotice, Loading, buttonClass } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { itemAdded } from '../cart/cartSlice';
import { ProductArt } from './ProductArt';
import { availability, maxUnits } from './availability';

export function ProductPage() {
  const { id = '' } = useParams();
  const { data: product, error, refetch } = useProductQuery(id);
  const inCart = useAppSelector((state) => state.cart.find((item) => item.productId === id)?.quantity ?? 0);
  const dispatch = useAppDispatch();
  const catalogSearch = (useLocation().state as { catalogSearch?: string } | null)?.catalogSearch ?? '';
  useTitle(product?.name ?? 'Producto');

  if (isNotFound(error)) {
    return (
      <EmptyState title="Este producto no existe">
        <Link to="/" className={buttonClass()}>
          Ver productos
        </Link>
      </EmptyState>
    );
  }
  if (error) return <ErrorNotice message={errorMessage(error)} onRetry={() => void refetch()} />;
  if (!product) return <Loading label="Cargando producto…" />;

  const soldOut = product.stock === 0;
  const limitReached = inCart >= maxUnits(product.stock);

  return (
    <>
      <Link to={`/${catalogSearch}`} className="inline-flex min-h-11 items-center gap-2 font-medium text-pitch-700 hover:underline">
        <ArrowLeft aria-hidden className="size-4" />
        Volver al catálogo
      </Link>
      <article className="mt-3 grid gap-8 md:grid-cols-2">
        <ProductArt category={product.category} className="aspect-square rounded-2xl" />
        <div>
          <p className="text-soft">{CATEGORY_LABELS[product.category]}</p>
          <h1 className="mt-1 text-4xl font-extrabold tracking-tight">{product.name}</h1>
          <p className="mt-4 text-3xl font-bold tabular-nums">{formatPrice(product.price)}</p>
          <p className="mt-4 max-w-prose text-lg text-soft">{product.description}</p>
          <dl className="mt-6 grid grid-cols-[auto_1fr] gap-x-6 gap-y-2 border-t border-line pt-6">
            <dt className="text-soft">Disponibilidad</dt>
            <dd className="font-semibold">{availability(product)}</dd>
            {product.weightGrams !== null && (
              <>
                <dt className="text-soft">Peso</dt>
                <dd>{product.weightGrams} g</dd>
              </>
            )}
            {product.downloadSizeMb !== null && (
              <>
                <dt className="text-soft">Descarga</dt>
                <dd>{product.downloadSizeMb} MB</dd>
              </>
            )}
          </dl>
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <Button disabled={soldOut || limitReached} onClick={() => dispatch(itemAdded(product))}>
              Agregar al carrito
            </Button>
            {inCart > 0 && (
              <Link to="/carrito" className={buttonClass('secondary')}>
                Ver carrito ({inCart})
              </Link>
            )}
          </div>
          {limitReached && !soldOut && <p className="mt-3 text-soft">Ya tienes en el carrito todas las unidades disponibles.</p>}
        </div>
      </article>
    </>
  );
}
