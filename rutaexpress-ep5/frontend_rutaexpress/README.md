# frontend_rutaexpress

Frontend de RutaExpress en **Angular 17** (componentes standalone, signals, rutas con carga diferida).
Inicia sesión con **Microsoft Entra ID (IDaaS)** usando MSAL y envía el **JWT** en cada llamada al BFF.

## Qué hace

| Pantalla | Ruta | Qué permite |
|---|---|---|
| Inicio de sesión | `/` | Botón "Iniciar sesión con Microsoft" (flujo Authorization Code + PKCE, por redirección) |
| Envíos | `/envios` | Crear un envío y avanzarlo: Recibido → Aceptado → En ruta → Entregado (dispara los flujos de RabbitMQ y Kafka) |
| Catálogo | `/catalogo` | Ver y crear servicios de envío (crear uno publica un evento en Kafka) |
| Analítica | `/analitica` | Resumen calculado con los eventos de Kafka; se actualiza cada 5 s |

Todas las pantallas, salvo la de inicio, están protegidas con `MsalGuard`.

## Cómo viaja el JWT

```
Angular ──(MsalInterceptor agrega Authorization: Bearer <JWT>)──> BFF :8080 ──(reenvía el JWT)──> microservicios
```

- `src/app/auth/msal.config.ts`: configuración de MSAL, del guard y del interceptor (qué URLs reciben el token y con qué scope).
- `src/app/app.config.ts`: registra `MsalInterceptor` como `HTTP_INTERCEPTORS`.
- `src/app/auth/auth.service.ts`: sesión (cuenta activa), `login()` y `logout()`.
- El BFF y los microservicios validan el token contra `https://login.microsoftonline.com/<tenant>/v2.0`.

## Configurar el IDaaS (una sola vez)

1. Azure Portal → **Microsoft Entra ID** → **App registrations** → **New registration**.
   - Nombre: `rutaexpress-frontend`; cuentas: *solo este directorio*.
   - **Redirect URI**: plataforma **Single-page application (SPA)**, valor `http://localhost:4200`.
2. Copia el **Application (client) ID** y el **Directory (tenant) ID**.
3. **Expose an API** → *Application ID URI*: acepta el valor propuesto `api://<client-id>` → **Add a scope**:
   nombre `access_as_user`, quién puede dar consentimiento: *Admins and users*, estado *Enabled*.
4. **Manifest** → dentro de `api` deja `"requestedAccessTokenVersion": 2`
   (si queda en `null`/1, el token trae otro emisor y el BFF responde **401**).
5. **API permissions** → *Add a permission* → *My APIs* → `rutaexpress-frontend` → `access_as_user` →
   *Grant admin consent* si el botón está disponible.
6. Edita `src/environments/environment.ts`:
   ```ts
   msal: {
     tenantId: '<Directory (tenant) ID>',
     clientId: '<Application (client) ID>',
     redirectUri: 'http://localhost:4200',
     apiScope: 'api://<Application (client) ID>/access_as_user',
   }
   ```
7. En el backend, define la variable `AZURE_TENANT_ID` (el mismo tenant) antes de arrancar cada microservicio.

Mientras `environment.ts` tenga los valores `TU_...`, la pantalla de inicio avisa qué falta y no intenta redirigir a Microsoft.

## Ejecutar

Requisitos: Node.js 18.19 o superior (recomendado 20) y npm.

```bash
npm install
npm start            # http://localhost:4200
```

Antes, levanta el backend (ver `README-EP5.md`): al menos el **BFF (8080)** y los microservicios que quieras probar.
El BFF ya permite el origen `http://localhost:4200` en CORS.

| Comando | Para qué |
|---|---|
| `npm start` | Servidor de desarrollo en el puerto 4200 |
| `npm run build` | Compilación de producción en `dist/frontend-rutaexpress` |
| `npm test` | Pruebas unitarias (Karma + Jasmine, requiere Chrome) |

## Estructura

```
src/
  environments/environment.ts   URL del BFF y datos del IDaaS
  app/
    app.config.ts               providers: router, HttpClient, MSAL, interceptor
    app.routes.ts               rutas (carga diferida) y guards
    auth/                       msal.config, auth.service, configured.guard
    core/                       modelos, servicios HTTP (envíos, catálogo, analítica), errores, etapas del envío
    shared/route-line.component línea de ruta de un envío (componente reutilizable)
    pages/                      login, shipments, catalog, analytics
```

## Solución de problemas

| Síntoma | Causa probable |
|---|---|
| `AADSTS50011` al iniciar sesión | El Redirect URI de la App Registration no es exactamente `http://localhost:4200` y de tipo SPA |
| `AADSTS65001` / pide consentimiento | Falta crear el scope `access_as_user` o dar consentimiento (pasos 3 y 5) |
| Las pantallas muestran "Tu sesión expiró o el token no es válido" (401) | Token v1: revisa `requestedAccessTokenVersion: 2` (paso 4) y que `AZURE_TENANT_ID` sea el mismo tenant |
| "No hay conexión con el servidor" | El BFF no está levantado en `http://localhost:8080` |
| Error de CORS en la consola | Usa el puerto 4200 (el BFF solo permite 4200, 5173 y 3000) |

## Qué subir a GitHub

Solo el código fuente: el `.gitignore` excluye `node_modules/`, `dist/`, `.angular/` y archivos locales.
