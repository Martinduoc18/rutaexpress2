/**
 * Etapas por las que avanza un envío. Los códigos son los que entiende el backend:
 * shipments crea el envío en PENDING y notify envía email al pasar a ACEPTADO, EN_RUTA y ENTREGADO.
 */
export interface RouteStop {
  code: string;
  label: string;
  /** Texto del botón que lleva el envío desde esta etapa a la siguiente (null en la última). */
  action: string | null;
}

export const ROUTE_STOPS: readonly RouteStop[] = [
  { code: 'PENDING', label: 'Recibido', action: 'Aceptar envío' },
  { code: 'ACEPTADO', label: 'Aceptado', action: 'Sacar a ruta' },
  { code: 'EN_RUTA', label: 'En ruta', action: 'Confirmar entrega' },
  { code: 'ENTREGADO', label: 'Entregado', action: null },
];

/** Posición del estado en la ruta, o -1 si el backend devuelve un estado desconocido. */
export function stopIndex(status: string | null | undefined): number {
  const code = (status ?? '').toUpperCase();
  return ROUTE_STOPS.findIndex((stop) => stop.code === code);
}

export function stopLabel(status: string | null | undefined): string {
  const index = stopIndex(status);
  return index >= 0 ? ROUTE_STOPS[index].label : status || 'Sin estado';
}

export interface NextStep {
  next: RouteStop;
  action: string;
}

/** Siguiente etapa y texto de la acción, o null si el envío ya está entregado o el estado es desconocido. */
export function nextStop(status: string | null | undefined): NextStep | null {
  const index = stopIndex(status);
  if (index < 0 || index >= ROUTE_STOPS.length - 1) {
    return null;
  }
  return { next: ROUTE_STOPS[index + 1], action: ROUTE_STOPS[index].action ?? 'Avanzar' };
}
