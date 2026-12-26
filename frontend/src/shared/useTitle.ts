import { useEffect } from 'react';

/** Cada pantalla se distingue en la pestaña, el historial y los lectores de pantalla. */
export function useTitle(title: string) {
  useEffect(() => {
    document.title = `${title} | elcrack`;
  }, [title]);
}
