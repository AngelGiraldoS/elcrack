import { useSearchParams } from 'react-router';
import { useProductsQuery } from '../../shared/api';
import { errorMessage, isInvalidRequest } from '../../shared/errors';
import { Button, EmptyState, ErrorNotice, Loading, Pagination } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { Filters, type FilterValues } from './Filters';
import { ProductCard } from './ProductCard';

/** Los filtros viven en la URL: se pueden compartir y sobreviven a recargar. */
export function CatalogPage() {
  const [params, setParams] = useSearchParams();
  useTitle('Catálogo');
  const filters: FilterValues = {
    name: params.get('name') ?? '',
    category: params.get('category') ?? '',
    minPrice: params.get('minPrice') ?? '',
    maxPrice: params.get('maxPrice') ?? '',
    sort: params.get('sort') ?? 'NEWEST',
  };
  const page = Math.max(0, Math.trunc(Number(params.get('page'))) || 0);
  const { data, error, isFetching, refetch } = useProductsQuery({ ...filters, page });

  const apply = (values: FilterValues) =>
    setParams(Object.fromEntries(Object.entries(values).filter(([key, value]) => value && !(key === 'sort' && value === 'NEWEST'))));
  const goTo = (next: number) =>
    setParams((current) => {
      current.set('page', String(next));
      return current;
    });

  return (
    <>
      <h1 className="text-4xl font-extrabold tracking-tight sm:text-5xl">Equípate como un crack</h1>
      <p className="mt-2 mb-6 max-w-prose text-soft">Casa, deporte, lectura y trabajo en un solo carrito.</p>
      <Filters values={filters} onApply={apply} />
      <div className="mt-8" aria-busy={isFetching}>
        {isInvalidRequest(error) ? (
          <EmptyState title="Algún filtro no es válido">
            <p className="mb-4">Puede que el enlace esté incompleto o haya cambiado.</p>
            <Button variant="secondary" onClick={() => setParams({})}>
              Quitar filtros
            </Button>
          </EmptyState>
        ) : error ? (
          <ErrorNotice message={errorMessage(error)} onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading label="Cargando productos…" />
        ) : data.items.length === 0 && data.totalItems > 0 ? (
          <EmptyState title="No hay más productos">
            <Button variant="secondary" onClick={() => goTo(0)}>
              Volver a la primera página
            </Button>
          </EmptyState>
        ) : data.items.length === 0 ? (
          <EmptyState title="Ningún producto coincide">
            <p className="mb-4">Prueba con otro nombre o amplía el rango de precio.</p>
            <Button variant="secondary" onClick={() => setParams({})}>
              Quitar filtros
            </Button>
          </EmptyState>
        ) : (
          <>
            <p role="status" className="mb-4 text-soft">
              {data.totalItems === 1 ? '1 producto' : `${data.totalItems} productos`}
            </p>
            <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {data.items.map((product) => (
                <li key={product.id} className="grid">
                  <ProductCard product={product} />
                </li>
              ))}
            </ul>
            <Pagination page={data.page} totalPages={data.totalPages} onChange={goTo} />
          </>
        )}
      </div>
    </>
  );
}
