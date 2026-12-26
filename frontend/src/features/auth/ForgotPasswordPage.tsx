import { useState } from 'react';
import { Link } from 'react-router';
import { z } from 'zod';
import { useForgotPasswordMutation } from '../../shared/api';
import { SubmitForm } from '../../shared/SubmitForm';
import { useTitle } from '../../shared/useTitle';

const schema = z.object({ email: z.email('Escribe un correo válido') });

export function ForgotPasswordPage() {
  useTitle('Recuperar contraseña');
  const [request] = useForgotPasswordMutation();
  const [sent, setSent] = useState(false);

  return (
    <section className="mx-auto max-w-md py-6">
      <h1 className="text-3xl font-extrabold">Recupera tu contraseña</h1>
      {sent ? (
        <p role="status" className="mt-6">
          Si hay una cuenta con ese correo, te enviamos un enlace que vence en 30 minutos. Revisa también el correo no deseado.
        </p>
      ) : (
        <>
          <p className="mt-3 text-soft">Te enviaremos un enlace para elegir una nueva.</p>
          <SubmitForm
            schema={schema}
            fields={[{ name: 'email', label: 'Correo', type: 'email', autoComplete: 'email' }]}
            action="Enviar enlace"
            onSubmit={async (values) => {
              await request(values).unwrap();
              setSent(true);
            }}
          />
        </>
      )}
      <Link to="/ingresar" className="mt-6 inline-block font-semibold text-pitch-700 underline">
        Volver a ingresar
      </Link>
    </section>
  );
}
