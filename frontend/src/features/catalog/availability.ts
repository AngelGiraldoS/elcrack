import type { Product } from '../../shared/types';

/** Tope por línea que también exige la API. */
export const MAX_PER_LINE = 99;

export const maxUnits = (stock: number | null) => Math.min(stock ?? MAX_PER_LINE, MAX_PER_LINE);

export function availability(product: Product): string {
  if (product.stock === null) return 'Descarga inmediata';
  if (product.stock === 0) return 'Agotado';
  if (product.stock <= 5) return product.stock === 1 ? 'Última unidad' : `Últimas ${product.stock} unidades`;
  return 'Disponible';
}
