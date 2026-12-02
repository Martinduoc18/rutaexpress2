import { Routes } from '@angular/router';
import { MsalGuard } from '@azure/msal-angular';
import { configuredGuard } from './auth/configured.guard';

// Rutas protegidas: primero se verifica la configuración del IDaaS y luego la sesión (MsalGuard).
const protectedRoute = [configuredGuard, MsalGuard];

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Iniciar sesión · RutaExpress',
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'envios',
    title: 'Envíos · RutaExpress',
    canActivate: protectedRoute,
    loadComponent: () =>
      import('./pages/shipments/shipments.component').then((m) => m.ShipmentsComponent),
  },
  {
    path: 'catalogo',
    title: 'Catálogo · RutaExpress',
    canActivate: protectedRoute,
    loadComponent: () => import('./pages/catalog/catalog.component').then((m) => m.CatalogComponent),
  },
  {
    path: 'analitica',
    title: 'Analítica · RutaExpress',
    canActivate: protectedRoute,
    loadComponent: () =>
      import('./pages/analytics/analytics.component').then((m) => m.AnalyticsComponent),
  },
  { path: '**', redirectTo: '' },
];
