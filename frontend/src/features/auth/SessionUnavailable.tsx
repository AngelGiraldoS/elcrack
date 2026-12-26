import { useAppDispatch } from '../../app/store';
import { ErrorNotice } from '../../shared/ui';
import { sessionRestoring } from './authSlice';

export function SessionUnavailable() {
  const dispatch = useAppDispatch();
  return (
    <ErrorNotice
      message="No pudimos recuperar tu sesión. Puede ser un fallo temporal."
      onRetry={() => dispatch(sessionRestoring())}
    />
  );
}
