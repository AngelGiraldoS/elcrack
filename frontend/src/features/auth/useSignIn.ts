import { useLocation, useNavigate } from 'react-router';
import { useAppDispatch } from '../../app/store';
import { useCompleteLoginMutation, useLoginMutation } from '../../shared/api';
import type { Session } from '../../shared/types';
import { sessionStarted } from './authSlice';
import { rememberSession } from './refreshSession';

export function useSignIn() {
  const [login] = useLoginMutation();
  const [completeLogin] = useCompleteLoginMutation();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? '/';

  const start = async (session: Session) => {
    rememberSession();
    dispatch(sessionStarted(session));
    await navigate(from, { replace: true });
  };

  return {
    /** Devuelve un permiso para el segundo paso si la cuenta lo exige; si no, la sesión queda iniciada. */
    signIn: async (credentials: { email: string; password: string }): Promise<string | undefined> => {
      const result = await login(credentials).unwrap();
      if ('mfaToken' in result) return result.mfaToken;
      await start(result);
      return undefined;
    },
    completeSignIn: async (step: { mfaToken: string; code: string }) => start(await completeLogin(step).unwrap()),
  };
}
