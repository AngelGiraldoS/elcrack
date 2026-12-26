import { Navigate, Outlet, useLocation } from 'react-router';
import { useAppSelector } from '../../app/store';
import { EmptyState, Loading } from '../../shared/ui';
import { SessionUnavailable } from './SessionUnavailable';

/** Solo mejora la experiencia: la autorización real la decide el backend en cada petición. */
export function RequireAuth({ role }: { role?: 'ADMIN' }) {
  const { status, user, signedOut } = useAppSelector((state) => state.auth);
  const location = useLocation();

  if (status === 'restoring') return <Loading label="Recuperando tu sesión…" />;
  if (status === 'unavailable') return <SessionUnavailable />;
  if (signedOut) return <Navigate to="/" replace />;
  if (!user) return <Navigate to="/ingresar" replace state={{ from: location.pathname }} />;
  if (role && user.role !== role) {
    return <EmptyState title="Sin acceso">Esta sección es solo para administradores.</EmptyState>;
  }
  return <Outlet />;
}
