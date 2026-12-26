import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useLocation } from 'react-router';
import { z } from 'zod';
import { errorMessage } from '../../shared/errors';
import { Button, ErrorNotice, Field } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { useSignIn } from './useSignIn';

const schema = z.object({
  email: z.email('Escribe un correo válido'),
  password: z.string().min(1, 'Escribe tu contraseña'),
});

export function LoginPage() {
  const signIn = useSignIn();
  useTitle('Ingresar');
  const location = useLocation();
  const [failure, setFailure] = useState<string>();
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '' },
  });

  const submit = handleSubmit(async (values) => {
    setFailure(undefined);
    try {
      await signIn(values);
    } catch (error) {
      setFailure(errorMessage(error));
    }
  });

  return (
    <section className="mx-auto max-w-md py-6">
      <h1 className="text-3xl font-extrabold">Ingresa a tu cuenta</h1>
      <form noValidate onSubmit={(event) => void submit(event)} className="mt-6 space-y-5">
        {failure && <ErrorNotice message={failure} />}
        <Field label="Correo" type="email" autoComplete="email" error={formState.errors.email?.message} {...register('email')} />
        <Field label="Contraseña" type="password" autoComplete="current-password" error={formState.errors.password?.message} {...register('password')} />
        <Button type="submit" busy={formState.isSubmitting} className="w-full">
          Ingresar
        </Button>
      </form>
      <p className="mt-6 text-soft">
        ¿Aún no tienes cuenta?{' '}
        <Link to="/registro" state={location.state} className="font-semibold text-pitch-700 underline">
          Crear cuenta
        </Link>
      </p>
    </section>
  );
}
