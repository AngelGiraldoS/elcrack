import { Link, useLocation } from 'react-router';
import { CATEGORY_LABELS, formatPrice } from '../../shared/format';
import type { Product } from '../../shared/types';
import { ProductArt } from './ProductArt';
import { availability } from './availability';

export function ProductCard({ product }: { product: Product }) {
  const { search } = useLocation();
  return (
    <article className="group relative flex flex-col overflow-hidden rounded-2xl border border-line bg-white transition-colors hover:border-pitch-600">
      <ProductArt category={product.category} className="aspect-[4/3]" />
      <div className="flex flex-1 flex-col p-4">
        <p className="text-sm text-soft">{CATEGORY_LABELS[product.category]}</p>
        <h2 className="mt-1 text-lg leading-snug font-bold">
          <Link to={`/productos/${product.id}`} state={{ catalogSearch: search }} className="after:absolute after:inset-0 group-hover:underline">
            {product.name}
          </Link>
        </h2>
        <div className="mt-auto flex items-baseline justify-between gap-3 pt-4">
          <span className="text-lg font-bold tabular-nums">{formatPrice(product.price)}</span>
          <span className="text-right text-sm text-soft">{availability(product)}</span>
        </div>
      </div>
    </article>
  );
}
