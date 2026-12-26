import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useLocation } from 'react-router';
import { z } from 'zod';
import { useRegisterMutation } from '../../shared/api';
import { errorMessage } from '../../shared/errors';
import { Button, ErrorNotice, Field } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { useSignIn } from './useSignIn';

const schema = z
  .object({
    fullName: z.string().trim().min(2, 'Escribe tu nombre').max(100, 'Máximo 100 caracteres'),
    email: z.email('Escribe un correo válido'),
    password: z.string().min(12, 'Usa al menos 12 caracteres').max(128, 'Máximo 128 caracteres'),
    confirmation: z.string(),
  })
  .refine((data) => data.password === data.confirmation, {
    path: ['confirmation'],
    message: 'Las contraseñas no coinciden',
  });

export function RegisterPage() {
  const [createAccount] = useRegisterMutation();
  const signIn = useSignIn();
  useTitle('Crear cuenta');
  const location = useLocation();
  const [failure, setFailure] = useState<string>();
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { fullName: '', email: '', password: '', confirmation: '' },
  });
  const { errors } = formState;

  const submit = handleSubmit(async ({ fullName, email, password }) => {
    setFailure(undefined);
    try {
      await createAccount({ fullName, email, password }).unwrap();
    } catch (error) {
      setFailure(errorMessage(error));
      return;
    }
    try {
      await signIn({ email, password });
    } catch {
      setFailure('Tu cuenta quedó creada, pero no pudimos iniciar la sesión. Ve a Ingresar y usa tus datos.');
    }
  });

  return (
    <section className="mx-auto max-w-md py-6">
      <h1 className="text-3xl font-extrabold">Crea tu cuenta</h1>
      <form noValidate onSubmit={(event) => void submit(event)} className="mt-6 space-y-5">
        {failure && <ErrorNotice message={failure} />}
        <Field label="Nombre completo" autoComplete="name" error={errors.fullName?.message} {...register('fullName')} />
        <Field label="Correo" type="email" autoComplete="email" error={errors.email?.message} {...register('email')} />
        <Field
          label="Contraseña"
          type="password"
          autoComplete="new-password"
          hint="Mínimo 12 caracteres. Una frase que recuerdes funciona bien."
          error={errors.password?.message}
          {...register('password')}
        />
        <Field label="Repite la contraseña" type="password" autoComplete="new-password" error={errors.confirmation?.message} {...register('confirmation')} />
        <Button type="submit" busy={formState.isSubmitting} className="w-full">
          Crear cuenta
        </Button>
      </form>
      <p className="mt-6 text-soft">
        ¿Ya tienes cuenta?{' '}
        <Link to="/ingresar" state={location.state} className="font-semibold text-pitch-700 underline">
          Ingresar
        </Link>
      </p>
    </section>
  );
}
