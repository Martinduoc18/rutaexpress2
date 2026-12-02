import { nextStop, stopIndex, stopLabel } from './route-stops';

describe('route-stops', () => {
  it('ubica cada estado en la ruta', () => {
    expect(stopIndex('PENDING')).toBe(0);
    expect(stopIndex('en_ruta')).toBe(2);
    expect(stopIndex('ENTREGADO')).toBe(3);
  });

  it('devuelve -1 y el texto original para estados desconocidos', () => {
    expect(stopIndex('CANCELADO')).toBe(-1);
    expect(stopLabel('CANCELADO')).toBe('CANCELADO');
    expect(stopLabel(null)).toBe('Sin estado');
  });

  it('propone la siguiente etapa con el texto de la acción', () => {
    const step = nextStop('PENDING');
    expect(step?.next.code).toBe('ACEPTADO');
    expect(step?.action).toBe('Aceptar envío');
    expect(nextStop('EN_RUTA')?.next.code).toBe('ENTREGADO');
  });

  it('no propone nada si ya se entregó o el estado es desconocido', () => {
    expect(nextStop('ENTREGADO')).toBeNull();
    expect(nextStop('CANCELADO')).toBeNull();
  });
});
