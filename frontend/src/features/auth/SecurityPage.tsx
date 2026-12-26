import { useState } from 'react';
import { z } from 'zod';
import { useConfirmMfaMutation, useDisableMfaMutation, useMfaStatusQuery, useSetupMfaMutation } from '../../shared/api';
import { errorMessage } from '../../shared/errors';
import { SubmitForm } from '../../shared/SubmitForm';
import type { MfaEnrollment } from '../../shared/types';
import { Button, ErrorNotice, Loading } from '../../shared/ui';
import { useTitle } from '../../shared/useTitle';
import { code, codeField } from './fields';
import { QrCode } from './QrCode';

const password = z.string().min(1, 'Escribe tu contraseña');
const passwordField = { name: 'password', label: 'Contraseña actual', type: 'password', autoComplete: 'current-password' };
const setupSchema = z.object({ password });
const confirmSchema = z.object({ code });
const disableSchema = z.object({ password, code });

function RecoveryCodes({ codes, onDone }: { codes: string[]; onDone: () => void }) {
  return (
    <>
      <p role="status" className="mt-4">
        El segundo factor está activo. Guarda estos códigos en un lugar seguro: cada uno te deja entrar una vez si pierdes el
        teléfono, y no los volveremos a mostrar.
      </p>
      <ul aria-label="Códigos de respaldo" className="mt-4 grid gap-2 rounded-lg border border-line p-4 font-mono sm:grid-cols-2">
        {codes.map((value) => (
          <li key={value}>{value}</li>
        ))}
      </ul>
      <Button className="mt-5 w-full" onClick={onDone}>
        Ya los guardé
      </Button>
    </>
  );
}

function EnableMfa({ onEnabled }: { onEnabled: (codes: string[]) => void }) {
  const [setup] = useSetupMfaMutation();
  const [confirm] = useConfirmMfaMutation();
  const [enrollment, setEnrollment] = useState<MfaEnrollment>();

  if (!enrollment) {
    return (
      <>
        <p className="mt-3 text-soft">
          Además de tu contraseña, pediremos un código de una aplicación como Google Authenticator, 1Password o Aegis.
        </p>
        <SubmitForm
          key="setup"
          schema={setupSchema}
          fields={[passwordField]}
          action="Activar segundo factor"
          onSubmit={async (values) => setEnrollment(await setup(values).unwrap())}
        />
      </>
    );
  }
  return (
    <>
      <p className="mt-3">Escanea este código con tu aplicación de autenticación y escribe el número que te muestre.</p>
      <div className="mt-4 flex flex-wrap items-center gap-5">
        <QrCode text={enrollment.uri} label="Código QR para la aplicación de autenticación" />
        <div className="min-w-0 flex-1 basis-40">
          <p className="text-sm text-soft">¿No puedes escanearlo? Escribe esta clave:</p>
          <p className="mt-1 font-mono break-all">{enrollment.secret}</p>
        </div>
      </div>
      <SubmitForm
        key="confirm"
        schema={confirmSchema}
        fields={[{ ...codeField, inputMode: 'numeric' }]}
        action="Confirmar"
        onSubmit={async (values) => onEnabled((await confirm(values).unwrap()).recoveryCodes)}
      />
    </>
  );
}

function DisableMfa({ codesLeft }: { codesLeft: number }) {
  const [disable] = useDisableMfaMutation();
  return (
    <>
      <p className="mt-3">
        Está activo. Te {codesLeft === 1 ? 'queda 1 código' : `quedan ${codesLeft} códigos`} de respaldo.
        {codesLeft < 3 && ' Para obtener códigos nuevos, desactívalo y vuelve a activarlo.'}
      </p>
      <SubmitForm
        schema={disableSchema}
        fields={[passwordField, { ...codeField, hint: 'De tu aplicación o uno de respaldo.' }]}
        action="Desactivar segundo factor"
        variant="danger"
        onSubmit={async (values) => {
          await disable(values).unwrap();
        }}
      />
    </>
  );
}

export function SecurityPage() {
  useTitle('Seguridad de la cuenta');
  const { data, error, refetch } = useMfaStatusQuery(undefined);
  const [recoveryCodes, setRecoveryCodes] = useState<string[]>();

  return (
    <section className="mx-auto max-w-lg py-6">
      <h1 className="text-3xl font-extrabold">Seguridad de la cuenta</h1>
      <div className="mt-6 rounded-2xl border border-line bg-white p-5">
        <h2 className="text-xl font-bold">Segundo factor</h2>
        {recoveryCodes ? (
          <RecoveryCodes codes={recoveryCodes} onDone={() => setRecoveryCodes(undefined)} />
        ) : error ? (
          <ErrorNotice message={errorMessage(error)} onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading label="Consultando tu cuenta…" />
        ) : data.enabled ? (
          <DisableMfa codesLeft={data.recoveryCodesLeft} />
        ) : (
          <EnableMfa onEnabled={setRecoveryCodes} />
        )}
      </div>
    </section>
  );
}
