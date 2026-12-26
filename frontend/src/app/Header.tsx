import { LogOut, ShieldCheck, ShoppingBag } from 'lucide-react';
import { Link, NavLink, useNavigate } from 'react-router';
import { closeSession } from '../features/auth/refreshSession';
import { signedOut } from '../features/auth/authSlice';
import { selectCartCount } from '../features/cart/cartSlice';
import { useAppDispatch, useAppSelector } from './store';

const navClass = ({ isActive }: { isActive: boolean }) =>
  `inline-flex min-h-11 items-center gap-2 rounded-lg px-3 font-medium hover:bg-pitch-700 ${isActive ? 'text-lime-kick' : 'text-white'}`;

export function Header() {
  const { user, status } = useAppSelector((state) => state.auth);
  const cartCount = useAppSelector(selectCartCount);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const logout = async () => {
    await closeSession();
    dispatch(signedOut());
    void navigate('/');
  };

  return (
    <header className="bg-pitch-900 text-white">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-2 px-4 py-2 sm:px-6">
        <Link to="/" className="mr-auto py-2 font-display text-2xl font-extrabold tracking-tight">
          el<span className="text-lime-kick">crack</span>
        </Link>
        <nav aria-label="Principal" className="flex flex-wrap items-center">
          {user?.role === 'ADMIN' && (
            <NavLink to="/admin/productos" className={navClass}>
              Administrar
            </NavLink>
          )}
          {user && (
            <NavLink to="/pedidos" className={navClass}>
              Mis pedidos
            </NavLink>
          )}
          {(status === 'anonymous' || status === 'unavailable') && (
            <NavLink to="/ingresar" className={navClass}>
              Ingresar
            </NavLink>
          )}
          <NavLink to="/carrito" className={navClass} aria-label={`Carrito, ${cartCount} ${cartCount === 1 ? 'artículo' : 'artículos'}`}>
            <ShoppingBag aria-hidden className="size-5" />
            <span className="min-w-6 rounded-full bg-lime-kick px-1.5 text-center text-sm font-bold tabular-nums text-pitch-950">
              {cartCount}
            </span>
          </NavLink>
          {user && (
            <NavLink to="/cuenta/seguridad" className={navClass} aria-label="Seguridad de la cuenta">
              <ShieldCheck aria-hidden className="size-5" />
            </NavLink>
          )}
          {user && (
            <button type="button" onClick={() => void logout()} aria-label="Cerrar sesión" className={navClass({ isActive: false })}>
              <LogOut aria-hidden className="size-5" />
            </button>
          )}
        </nav>
      </div>
    </header>
  );
}
