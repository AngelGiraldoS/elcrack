interface Problem {
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
}

const asProblem = (error: unknown): Problem | undefined => {
  if (typeof error !== 'object' || error === null || !('data' in error)) return undefined;
  const { data } = error;
  return typeof data === 'object' && data !== null ? data : undefined;
};

export function errorMessage(error: unknown): string {
  const problem = asProblem(error);
  if (problem?.errors) return Object.entries(problem.errors).map(([field, text]) => `${field}: ${text}`).join('. ');
  return problem?.detail ?? 'No pudimos conectar con la tienda. Revisa tu conexión e inténtalo de nuevo.';
}

const statusOf = (error: unknown): unknown =>
  typeof error === 'object' && error !== null && 'status' in error ? error.status : undefined;

/** El servidor respondió y rechazó los datos: repetir la misma petición daría lo mismo. */
export const isInvalidRequest = (error: unknown): boolean => statusOf(error) === 400 || statusOf(error) === 422;

/** No se sabe si el servidor llegó a procesar la petición. */
export const isUncertain = (error: unknown): boolean => {
  const status = statusOf(error);
  return typeof status !== 'number' || status >= 500;
};

/** El identificador no existe o ni siquiera tiene formato válido: reintentar no serviría. */
export const isNotFound = (error: unknown): boolean => statusOf(error) === 404 || statusOf(error) === 400;
