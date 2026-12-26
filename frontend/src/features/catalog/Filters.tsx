import { zodResolver } from '@hookform/resolvers/zod';
import { Search } from 'lucide-react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { CATEGORY_LABELS } from '../../shared/format';
import { Button, Field, Select } from '../../shared/ui';

const price = z.string().regex(/^\d{0,8}([.]\d{1,2})?$/, 'Usa un número, por ejemplo 49.90');

const schema = z
  .object({ name: z.string().max(120, 'Máximo 120 caracteres'), category: z.string(), minPrice: price, maxPrice: price, sort: z.string() })
  .refine((f) => !f.minPrice || !f.maxPrice || Number(f.minPrice) <= Number(f.maxPrice), {
    path: ['maxPrice'],
    message: 'Debe ser mayor que el mínimo',
  });

export type FilterValues = z.infer<typeof schema>;

const SORTS = { NEWEST: 'Más recientes', PRICE_ASC: 'Menor precio', PRICE_DESC: 'Mayor precio', NAME: 'Nombre' };

export function Filters({ values, onApply }: { values: FilterValues; onApply: (values: FilterValues) => void }) {
  const { register, handleSubmit, formState } = useForm({ resolver: zodResolver(schema), values });
  const { errors } = formState;
  return (
    <form
      role="search"
      noValidate
      onSubmit={(event) => void handleSubmit(onApply)(event)}
      className="grid grid-cols-2 items-start gap-4 rounded-2xl border border-line bg-white p-4 lg:grid-cols-[2fr_1.2fr_1fr_1fr_1.2fr_auto]"
    >
      <Field label="Nombre" type="search" placeholder="Buscar productos" error={errors.name?.message} className="col-span-2 lg:col-span-1" {...register('name')} />
      <Select label="Categoría" options={CATEGORY_LABELS} placeholder="Todas" {...register('category')} />
      <Select label="Ordenar por" options={SORTS} className="lg:order-5" {...register('sort')} />
      <Field label="Precio mínimo" inputMode="decimal" error={errors.minPrice?.message} {...register('minPrice')} />
      <Field label="Precio máximo" inputMode="decimal" error={errors.maxPrice?.message} {...register('maxPrice')} />
      <Button type="submit" className="col-span-2 lg:order-6 lg:col-span-1 lg:mt-[1.625rem]">
        <Search aria-hidden className="size-4" />
        Buscar
      </Button>
    </form>
  );
}
