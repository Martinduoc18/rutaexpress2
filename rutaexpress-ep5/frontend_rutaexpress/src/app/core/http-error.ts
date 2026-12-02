import { HttpErrorResponse } from '@angular/common/http';
import { environment } from '../../environments/environment';

/** Traduce un error HTTP a un mensaje que dice qué pasó y qué hacer. */
export function describeError(err: unknown, fallback: string): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return `No hay conexión con el servidor (${environment.apiBaseUrl}). Revisa que el BFF esté levantado.`;
    }
    if (err.status === 401) {
      return 'Tu sesión expiró o el token no es válido. Cierra sesión y vuelve a entrar.';
    }
    if (err.status === 403) {
      return 'Tu cuenta no tiene permiso para esta acción.';
    }
    if (err.status === 404) {
      return 'El recurso ya no existe. Actualiza la lista.';
    }
    if (err.status === 400) {
      return 'El servidor rechazó los datos. Revisa el formulario e intenta de nuevo.';
    }
    if (err.status >= 500) {
      return `Un servicio no respondió bien (error ${err.status}). Intenta de nuevo en unos segundos.`;
    }
  }
  return fallback;
}
