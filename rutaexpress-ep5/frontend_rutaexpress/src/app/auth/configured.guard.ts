import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { isMsalConfigured } from './msal.config';

/**
 * Si todavía no se configuró el IDaaS (environment.ts con valores de ejemplo) manda al inicio,
 * donde se explica qué falta, en vez de redirigir a un login de Microsoft que no existe.
 */
export const configuredGuard: CanActivateFn = () =>
  isMsalConfigured ? true : inject(Router).createUrlTree(['/']);
