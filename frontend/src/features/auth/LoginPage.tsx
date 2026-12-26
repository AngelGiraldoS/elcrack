import { useState } from 'react';
import { Link, useLocation } from 'react-router';
import { z } from 'zod';
import { SubmitForm } from '../../shared/SubmitForm';
import { useTitle } from '../../shared/useTitle';
import { code, codeField } from './fields';
import { useSignIn } from './useSignIn';

const schema = z.object({
  email: z.email('Escribe un correo válido'),
  password: z.string().min(1, 'Escribe tu contraseña'),
});
const codeSchema = z.object({ code });

export function LoginPage() {
  const { signIn, completeSignIn } = useSignIn();
  useTitle('Ingresar');
  const location = useLocation();
  const [mfaToken, setMfaToken] = useState<string>();

  if (mfaToken) {
    return (
      <section className="mx-auto max-w-md py-6">
        <h1 className="text-3xl font-extrabold">Confirma que eres tú</h1>
        <p className="mt-3 text-soft">Escribe el código de tu aplicación de autenticación o uno de respaldo.</p>
        <SubmitForm
          key="code"
          schema={codeSchema}
          fields={[{ ...codeField, autoFocus: true }]}
          action="Continuar"
          onSubmit={(values) => completeSignIn({ mfaToken, ...values })}
        />
        <button type="button" onClick={() => setMfaToken(undefined)} className="mt-6 min-h-11 font-semibold text-pitch-700 underline">
          Empezar de nuevo
        </button>
      </section>
    );
  }
  return (
    <section className="mx-auto max-w-md py-6">
      <h1 className="text-3xl font-extrabold">Ingresa a tu cuenta</h1>
      <SubmitForm
        key="password"
        schema={schema}
        fields={[
          { name: 'email', label: 'Correo', type: 'email', autoComplete: 'email' },
          { name: 'password', label: 'Contraseña', type: 'password', autoComplete: 'current-password' },
        ]}
        action="Ingresar"
        onSubmit={async (values) => setMfaToken(await signIn(values))}
      />
      <Link to="/recuperar" className="mt-6 inline-block font-semibold text-pitch-700 underline">
        ¿Olvidaste tu contraseña?
      </Link>
      <p className="mt-3 text-soft">
        ¿Aún no tienes cuenta?{' '}
        <Link to="/registro" state={location.state} className="font-semibold text-pitch-700 underline">
          Crear cuenta
        </Link>
      </p>
    </section>
  );
}
