import { z } from 'zod';

export const newPassword = {
  password: z.string().min(12, 'Usa al menos 12 caracteres').max(128, 'Máximo 128 caracteres'),
  confirmation: z.string(),
};

export const samePassword = (data: { password: string; confirmation: string }) => data.password === data.confirmation;
export const DIFFERENT_PASSWORDS = { path: ['confirmation'], message: 'Las contraseñas no coinciden' };

export const NEW_PASSWORD_HINT = 'Mínimo 12 caracteres. Una frase que recuerdes funciona bien.';

export const code = z.string().trim().min(1, 'Escribe el código').max(40, 'Revisa el código');

export const codeField = {
  name: 'code',
  label: 'Código',
  autoComplete: 'one-time-code',
  autoCapitalize: 'none',
  spellCheck: false,
};
