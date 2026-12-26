import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { z } from 'zod';
import { useSaveProductMutation } from '../../shared/api';
import { errorMessage } from '../../shared/errors';
import { CATEGORY_LABELS } from '../../shared/format';
import type { Product } from '../../shared/types';
import { Button, ErrorNotice, Field, Select } from '../../shared/ui';

const whole = (min: number) =>
  z.string().refine((value) => /^\d{1,7}$/.test(value) && Number(value) >= min && Number(value) <= 1_000_000, `Usa un entero desde ${min}`);
const common = {
  name: z.string().trim().min(1, 'Escribe el nombre').max(120, 'Máximo 120 caracteres'),
  description: z.string().max(2000, 'Máximo 2000 caracteres'),
  category: z.enum(['ELECTRONICS', 'HOME', 'SPORTS', 'BOOKS', 'SOFTWARE']),
  price: z.string().refine((value) => /^\d{1,8}([.]\d{1,2})?$/.test(value) && Number(value) > 0, 'Usa un precio como 49.90'),
};
const schema = z.discriminatedUnion('type', [
  z.object({ type: z.literal('PHYSICAL'), ...common, stock: whole(0), weightGrams: whole(1), downloadSizeMb: z.string() }),
  z.object({ type: z.literal('DIGITAL'), ...common, stock: z.string(), weightGrams: z.string(), downloadSizeMb: whole(1) }),
]);

const text = (value: number | null | undefined) => value?.toString() ?? '';

export function ProductForm({ product, onDone }: { product?: Product; onDone: () => void }) {
  const [save] = useSaveProductMutation();
  const [failure, setFailure] = useState<string>();
  const { register, handleSubmit, control, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      type: product?.type ?? 'PHYSICAL',
      name: product?.name ?? '',
      description: product?.description ?? '',
      category: product?.category ?? 'ELECTRONICS',
      price: text(product?.price),
      stock: text(product?.stock),
      weightGrams: text(product?.weightGrams),
      downloadSizeMb: text(product?.downloadSizeMb),
    },
  });
  const { errors } = formState;
  const physical = useWatch({ control, name: 'type' }) === 'PHYSICAL';

  const submit = handleSubmit(async (values) => {
    setFailure(undefined);
    const isPhysical = values.type === 'PHYSICAL';
    try {
      await save({
        id: product?.id,
        data: {
          version: product?.version,
          type: values.type,
          name: values.name,
          description: values.description,
          category: values.category,
          price: Number(values.price),
          stock: isPhysical ? Number(values.stock) : null,
          weightGrams: isPhysical ? Number(values.weightGrams) : null,
          downloadSizeMb: isPhysical ? null : Number(values.downloadSizeMb),
        },
      }).unwrap();
      onDone();
    } catch (error) {
      setFailure(errorMessage(error));
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="mt-6 grid gap-4 rounded-2xl border border-line bg-white p-5 sm:grid-cols-2">
      <h2 className="text-xl font-bold sm:col-span-2">{product ? `Editar ${product.name}` : 'Nuevo producto'}</h2>
      {!product && <Select label="Tipo" options={{ PHYSICAL: 'Físico', DIGITAL: 'Digital' }} {...register('type')} />}
      <Select label="Categoría" options={CATEGORY_LABELS} {...register('category')} />
      <Field label="Nombre" error={errors.name?.message} {...register('name')} />
      <Field label="Precio (USD)" inputMode="decimal" error={errors.price?.message} {...register('price')} />
      <Field label="Descripción" className="sm:col-span-2" error={errors.description?.message} {...register('description')} />
      {physical ? (
        <>
          <Field label="Stock" inputMode="numeric" error={errors.stock?.message} {...register('stock')} />
          <Field label="Peso (g)" inputMode="numeric" error={errors.weightGrams?.message} {...register('weightGrams')} />
        </>
      ) : (
        <Field label="Tamaño de descarga (MB)" inputMode="numeric" error={errors.downloadSizeMb?.message} {...register('downloadSizeMb')} />
      )}
      {failure && (
        <div className="sm:col-span-2">
          <ErrorNotice message={failure} />
        </div>
      )}
      <div className="flex gap-3 sm:col-span-2">
        <Button type="submit" busy={formState.isSubmitting}>
          Guardar producto
        </Button>
        <Button variant="secondary" onClick={onDone}>
          Cancelar
        </Button>
      </div>
    </form>
  );
}
