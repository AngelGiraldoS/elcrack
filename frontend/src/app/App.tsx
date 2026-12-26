import { lazy, Suspense, useEffect } from 'react';
import { Link, Route, Routes, useLocation, useNavigationType } from 'react-router';
import { LoginPage } from '../features/auth/LoginPage';
import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage';
import { ResetPasswordPage } from '../features/auth/ResetPasswordPage';
import { RegisterPage } from '../features/auth/RegisterPage';
import { RequireAuth } from '../features/auth/RequireAuth';
import { sessionEnded, sessionRestoring, sessionStarted, sessionUnavailable, signedOut } from '../features/auth/authSlice';
import { HINT_KEY, mayHaveSession, refreshSession } from '../features/auth/refreshSession';
import { CartPage } from '../features/cart/CartPage';
import { CART_KEY, cartReplaced, loadCart } from '../features/cart/cartSlice';
import { CatalogPage } from '../features/catalog/CatalogPage';
import { ProductPage } from '../features/catalog/ProductPage';
import { OrdersPage } from '../features/orders/OrdersPage';
import { EmptyState, Loading } from '../shared/ui';
import { useTitle } from '../shared/useTitle';
import { Header } from './Header';
import { useAppDispatch, useAppSelector } from './store';

// Los compradores no descargan el código de administración.
const AdminProductsPage = lazy(async () => ({
  default: (await import('../features/admin/AdminProductsPage')).AdminProductsPage,
}));

// Se descarga solo al abrirla: incluye el generador de códigos QR.
const SecurityPage = lazy(async () => ({
  default: (await import('../features/auth/SecurityPage')).SecurityPage,
}));

/** El access token vive en memoria: al recargar, la cookie HttpOnly recupera la sesión. */
function useSessionRestore() {
  const dispatch = useAppDispatch();
  const pending = useAppSelector((state) => state.auth.status === 'restoring');
  useEffect(() => {
    if (!pending) return;
    if (!mayHaveSession()) {
      dispatch(sessionEnded());
      return;
    }
    void refreshSession().then((result) => {
      if (result === 'ended') dispatch(sessionEnded());
      else if (result === 'unavailable') dispatch(sessionUnavailable());
      else dispatch(sessionStarted(result));
    });
  }, [dispatch, pending]);
}

/** El evento storage solo llega a las demás pestañas: aquí adoptan el carrito y la sesión de la que cambió. */
function useOtherTabs() {
  const dispatch = useAppDispatch();
  const status = useAppSelector((state) => state.auth.status);
  useEffect(() => {
    const onStorage = ({ key, newValue }: StorageEvent) => {
      if (key === CART_KEY) dispatch(cartReplaced(loadCart()));
      if (key !== HINT_KEY) return;
      if (newValue === null) dispatch(signedOut());
      else if (status === 'anonymous') dispatch(sessionRestoring());
    };
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, [dispatch, status]);
}

/** Una página nueva empieza arriba; al retroceder, el navegador conserva la posición. */
function useScrollToTop() {
  const { pathname, search } = useLocation();
  const type = useNavigationType();
  useEffect(() => {
    if (type !== 'POP') window.scrollTo(0, 0);
  }, [pathname, search, type]);
}

function NotFoundPage() {
  useTitle('Página no encontrada');
  return (
    <EmptyState title="Esta página no existe">
      <Link to="/" className="font-semibold text-pitch-700 underline">
        Volver al catálogo
      </Link>
    </EmptyState>
  );
}

export function App() {
  useSessionRestore();
  useOtherTabs();
  useScrollToTop();
  return (
    <>
      <a href="#contenido" className="sr-only focus:not-sr-only focus:absolute focus:z-20 focus:bg-white focus:p-3">
        Saltar al contenido
      </a>
      <Header />
      <main id="contenido" className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <Routes>
          <Route index element={<CatalogPage />} />
          <Route path="productos/:id" element={<ProductPage />} />
          <Route path="carrito" element={<CartPage />} />
          <Route path="ingresar" element={<LoginPage />} />
          <Route path="registro" element={<RegisterPage />} />
          <Route path="recuperar" element={<ForgotPasswordPage />} />
          <Route path="restablecer" element={<ResetPasswordPage />} />
          <Route element={<RequireAuth />}>
            <Route
              path="cuenta/seguridad"
              element={
                <Suspense fallback={<Loading label="Cargando tu cuenta…" />}>
                  <SecurityPage />
                </Suspense>
              }
            />
            <Route path="pedidos" element={<OrdersPage />} />
          </Route>
          <Route element={<RequireAuth role="ADMIN" />}>
            <Route
              path="admin/productos"
              element={
                <Suspense fallback={<Loading label="Cargando administración…" />}>
                  <AdminProductsPage />
                </Suspense>
              }
            />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  );
}
