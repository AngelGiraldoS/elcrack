import type { Session } from '../../shared/types';

export const HINT_KEY = 'elcrack.had-session';

/** Pista sin valor de seguridad: evita pedir una sesión a quien nunca la inició. */
export const mayHaveSession = () => localStorage.getItem(HINT_KEY) === '1';
export const rememberSession = () => localStorage.setItem(HINT_KEY, '1');

const readCsrf = () =>
  document.cookie
    .split('; ')
    .find((entry) => entry.startsWith('XSRF-TOKEN='))
    ?.slice('XSRF-TOKEN='.length);

async function postWithCsrf(path: string): Promise<Response> {
  if (!readCsrf()) await fetch(`${window.location.origin}/api/v1/auth/csrf`);
  return fetch(`${window.location.origin}/api/v1/auth/${path}`, {
    method: 'POST',
    headers: { 'X-XSRF-TOKEN': readCsrf() ?? '' },
  });
}

/** El candado cubre todas las pestañas: evita rotar dos veces la misma sesión. */
const exclusive = <T>(task: () => Promise<T>): Promise<T> =>
  'locks' in navigator ? navigator.locks.request('elcrack.refresh', task) : task();

/** Solo un 401 confirma que la sesión terminó; un corte o un 5xx es temporal. */
export type RefreshResult = Session | 'ended' | 'unavailable';

let inFlight: Promise<RefreshResult> | null = null;

export function refreshSession(): Promise<RefreshResult> {
  inFlight ??= exclusive<RefreshResult>(async () => {
    try {
      const response = await postWithCsrf('refresh');
      if (response.ok) return (await response.json()) as Session;
      if (response.status !== 401) return 'unavailable';
      localStorage.removeItem(HINT_KEY);
      return 'ended';
    } catch {
      return 'unavailable';
    }
  }).finally(() => {
    inFlight = null;
  });
  return inFlight;
}

export async function closeSession(): Promise<void> {
  localStorage.removeItem(HINT_KEY);
  try {
    await exclusive(() => postWithCsrf('logout'));
  } catch {
    // Sin conexión: la sesión local se cierra igual y la del servidor vence sola.
  }
}
