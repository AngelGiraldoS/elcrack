import { z } from 'zod';

// Zod compila validadores con new Function y la CSP lo prohíbe. Debe ser la primera importación
// de main.tsx: la prueba de compatibilidad ocurre al crear los esquemas de cada módulo.
z.config({ jitless: true });
