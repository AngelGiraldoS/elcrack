import { defineConfig } from '@playwright/test';

/** Corre contra la aplicación completa levantada con docker compose. */
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  workers: 1,
  reporter: 'list',
  use: {
    baseURL: process.env.E2E_URL ?? 'http://localhost:8088',
    locale: 'es-CO',
    viewport: { width: 1280, height: 800 },
  },
});
