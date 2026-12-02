// Configuración del frontend. Completa tenantId y clientId con los datos de tu App Registration
// de Microsoft Entra ID (ver README.md, sección "Configurar el IDaaS").
export const environment = {
  production: false,

  // BFF (bff_rutaexpress). Es el único backend que llama el frontend.
  apiBaseUrl: 'http://localhost:8080',

  msal: {
    tenantId: 'TU_TENANT_ID',
    clientId: 'TU_CLIENT_ID',
    redirectUri: 'http://localhost:4200',
    // Scope expuesto por la propia App Registration ("Expose an API"). El BFF valida este token.
    apiScope: 'api://TU_CLIENT_ID/access_as_user',
  },
};
