import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

const backend = process.env.BACKEND_URL ?? 'http://localhost:8080';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // El proxy mantiene un solo origen: no hace falta abrir CORS en el backend.
  server: { port: 5173, proxy: { '/api': backend } },
  build: { sourcemap: false },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    include: ['src/**/*.test.{ts,tsx}'],
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/main.tsx', 'src/zodSetup.ts', 'src/test/**', 'src/**/*.test.*'],
      thresholds: { lines: 80, branches: 80, functions: 80, statements: 80 },
    },
  },
});
