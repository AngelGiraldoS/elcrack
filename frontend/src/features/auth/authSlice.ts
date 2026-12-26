import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import type { Session, User } from '../../shared/types';

interface AuthState {
  /** Salió a propósito: a diferencia de una sesión vencida, no debe volver a la página que veía. */
  signedOut?: boolean;
  /** unavailable: hay una sesión probable, pero el servidor no pudo confirmarla. */
  status: 'restoring' | 'authenticated' | 'anonymous' | 'unavailable';
  user: User | null;
  /** Solo en memoria. Nunca se escribe en localStorage ni en sessionStorage. */
  accessToken: string | null;
}

const initialState: AuthState = { status: 'restoring', user: null, accessToken: null };

const slice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    sessionStarted: (_, { payload }: PayloadAction<Session>): AuthState => ({
      status: 'authenticated',
      user: payload.user,
      accessToken: payload.accessToken,
    }),
    sessionEnded: (): AuthState => ({ status: 'anonymous', user: null, accessToken: null }),
    signedOut: (): AuthState => ({ status: 'anonymous', user: null, accessToken: null, signedOut: true }),
    sessionUnavailable: (): AuthState => ({ status: 'unavailable', user: null, accessToken: null }),
    sessionRestoring: (): AuthState => initialState,
  },
});

export const { sessionStarted, sessionEnded, signedOut, sessionUnavailable, sessionRestoring } = slice.actions;
export const authReducer = slice.reducer;
