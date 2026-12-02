import {
  MsalGuardConfiguration,
  MsalInterceptorConfiguration,
} from '@azure/msal-angular';
import {
  BrowserCacheLocation,
  IPublicClientApplication,
  InteractionType,
  LogLevel,
  PublicClientApplication,
} from '@azure/msal-browser';
import { environment } from '../../environments/environment';

/** true cuando ya se reemplazaron los valores de ejemplo de environment.ts. */
export const isMsalConfigured =
  !environment.msal.clientId.startsWith('TU_') && !environment.msal.tenantId.startsWith('TU_');

/** Instancia única de MSAL (Microsoft Entra ID como IDaaS, flujo Authorization Code + PKCE). */
export const msalInstance: IPublicClientApplication = new PublicClientApplication({
  auth: {
    clientId: environment.msal.clientId,
    authority: `https://login.microsoftonline.com/${environment.msal.tenantId}`,
    redirectUri: environment.msal.redirectUri,
    postLogoutRedirectUri: environment.msal.redirectUri,
  },
  cache: { cacheLocation: BrowserCacheLocation.LocalStorage },
  system: {
    loggerOptions: {
      piiLoggingEnabled: false,
      loggerCallback: (level: LogLevel, message: string, containsPii: boolean): void => {
        if (containsPii) {
          return;
        }
        switch (level) {
          case LogLevel.Error:
            console.error(message);
            break;
          case LogLevel.Warning:
            console.warn(message);
            break;
          default:
            break;
        }
      },
    },
  },
});

export function msalInstanceFactory(): IPublicClientApplication {
  return msalInstance;
}

/** El interceptor adjunta el access token (JWT) a todo lo que vaya al BFF. */
export function msalInterceptorConfigFactory(): MsalInterceptorConfiguration {
  const protectedResourceMap = new Map<string, Array<string>>();
  protectedResourceMap.set(`${environment.apiBaseUrl}/api/*`, [environment.msal.apiScope]);
  return { interactionType: InteractionType.Redirect, protectedResourceMap };
}

/** El guard exige sesión; si no hay, redirige al login de Microsoft. */
export function msalGuardConfigFactory(): MsalGuardConfiguration {
  return {
    interactionType: InteractionType.Redirect,
    authRequest: { scopes: [environment.msal.apiScope] },
    loginFailedRoute: '/',
  };
}
