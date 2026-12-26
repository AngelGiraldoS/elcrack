import { zodResolver } from '@hookform/resolvers/zod';
import { useState, type InputHTMLAttributes } from 'react';
import { useForm } from 'react-hook-form';
import type { z } from 'zod';
import { errorMessage } from './errors';
import { Button, ErrorNotice, Field } from './ui';

type Values = Record<string, string>;

interface FieldSpec extends InputHTMLAttributes<HTMLInputElement> {
  name: string;
  label: string;
  hint?: string;
}

interface Props<T extends Values> {
  schema: z.ZodType<T, Values>;
  fields: FieldSpec[];
  action: string;
  variant?: 'primary' | 'danger';
  onSubmit: (values: T) => Promise<void>;
}

/** Formulario de texto: valida, bloquea el doble envío y muestra el rechazo del servidor. */
export function SubmitForm<T extends Values>({ schema, fields, action, variant, onSubmit }: Props<T>) {
  const [failure, setFailure] = useState<string>();
  const { register, handleSubmit, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: Object.fromEntries(fields.map(({ name }) => [name, ''])),
  });

  const submit = handleSubmit(async (values) => {
    setFailure(undefined);
    try {
      await onSubmit(schema.parse(values));
    } catch (error) {
      setFailure(errorMessage(error));
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="mt-6 space-y-5">
      {failure && <ErrorNotice message={failure} />}
      {fields.map(({ name, ...field }) => (
        <Field key={name} error={formState.errors[name]?.message} {...field} {...register(name)} />
      ))}
      <Button type="submit" variant={variant} busy={formState.isSubmitting} className="w-full">
        {action}
      </Button>
    </form>
  );
}
