import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { z } from 'zod';
import { useAppDispatch } from '../../app/store';
import { useResetPasswordMutation } from '../../shared/api';
import { SubmitForm } from '../../shared/SubmitForm';
import { EmptyState } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { sessionEnded } from './authSlice';
import { DIFFERENT_PASSWORDS, NEW_PASSWORD_HINT, newPassword, samePassword } from './fields';
import { closeSession } from './refreshSession';

const schema = z.object(newPassword).refine(samePassword, DIFFERENT_PASSWORDS);
const linkClass = 'font-semibold text-pitch-700 underline';

export function ResetPasswordPage() {
  useTitle('Nueva contraseña');
  const { hash, pathname } = useLocation();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const [reset] = useResetPasswordMutation();
  const [token] = useState(() => new URLSearchParams(hash.slice(1)).get('token'));
  const [done, setDone] = useState(false);

  // El enlace sirve como contraseña: no debe quedar a la vista ni en el historial.
  useEffect(() => {
    if (hash) void navigate(pathname, { replace: true });
  }, [hash, pathname, navigate]);

  if (!token) {
    return (
      <EmptyState title="Este enlace está incompleto">
        <Link to="/recuperar" className={linkClass}>
          Pedir uno nuevo
        </Link>
      </EmptyState>
    );
  }
  return (
    <section className="mx-auto max-w-md py-6">
      <h1 className="text-3xl font-extrabold">Elige una contraseña nueva</h1>
      {done ? (
        <p role="status" className="mt-6">
          Tu contraseña cambió y cerramos todas tus sesiones.{' '}
          <Link to="/ingresar" className={linkClass}>
            Ingresar
          </Link>
        </p>
      ) : (
        <>
          <SubmitForm
            schema={schema}
            fields={[
              { name: 'password', label: 'Contraseña nueva', type: 'password', autoComplete: 'new-password', hint: NEW_PASSWORD_HINT },
              { name: 'confirmation', label: 'Repite la contraseña', type: 'password', autoComplete: 'new-password' },
            ]}
            action="Cambiar contraseña"
            onSubmit={async ({ password }) => {
              await reset({ token, password }).unwrap();
              setDone(true);
              await closeSession();
              dispatch(sessionEnded());
            }}
          />
          <Link to="/recuperar" className={`mt-6 inline-block ${linkClass}`}>
            Pedir otro enlace
          </Link>
        </>
      )}
    </section>
  );
}
