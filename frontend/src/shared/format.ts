import type { Category } from './types';

const currency = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'USD', currencyDisplay: 'narrowSymbol' });
const date = new Intl.DateTimeFormat('es-CO', { dateStyle: 'long', timeStyle: 'short' });

export const formatPrice = (value: number) => currency.format(value);
export const formatDate = (iso: string) => date.format(new Date(iso));

export const CATEGORY_LABELS: Record<Category, string> = {
  ELECTRONICS: 'Electrónica',
  HOME: 'Hogar',
  SPORTS: 'Deporte',
  BOOKS: 'Libros',
  SOFTWARE: 'Software',
};
