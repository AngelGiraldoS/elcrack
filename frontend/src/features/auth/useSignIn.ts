import { useLocation, useNavigate } from 'react-router';
import { useAppDispatch } from '../../app/store';
import { useLoginMutation } from '../../shared/api';
import { sessionStarted } from './authSlice';
import { rememberSession } from './refreshSession';

export function useSignIn() {
  const [login] = useLoginMutation();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? '/';

  return async (credentials: { email: string; password: string }) => {
    const session = await login(credentials).unwrap();
    rememberSession();
    dispatch(sessionStarted(session));
    await navigate(from, { replace: true });
  };
}
