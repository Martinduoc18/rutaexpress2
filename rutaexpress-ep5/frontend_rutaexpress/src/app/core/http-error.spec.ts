import { HttpErrorResponse } from '@angular/common/http';
import { describeError } from './http-error';

describe('describeError', () => {
  it('explica que no hay conexión cuando el estado es 0', () => {
    const message = describeError(new HttpErrorResponse({ status: 0 }), 'x');
    expect(message).toContain('BFF');
  });

  it('pide volver a iniciar sesión ante un 401', () => {
    expect(describeError(new HttpErrorResponse({ status: 401 }), 'x')).toContain('sesión');
  });

  it('usa el mensaje de respaldo con errores desconocidos', () => {
    expect(describeError(new Error('boom'), 'No se pudo.')).toBe('No se pudo.');
  });
});
