import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterAll, afterEach, beforeAll, vi } from 'vitest';
import { resetData, server } from './server';

// jsdom no implementa el desplazamiento.
window.scrollTo = vi.fn();

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }));
afterEach(() => {
  cleanup();
  server.resetHandlers();
  resetData();
  localStorage.clear();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});
afterAll(() => server.close());
