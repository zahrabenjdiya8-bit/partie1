import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { App } from './app/app';
import { routes } from './app/routes';
import { keycloak, tokenInterceptor } from './app/core/auth';

registerLocaleData(localeFr);

// La session Keycloak (OpenID Connect, code + PKCE) est établie avant d'afficher l'application.
keycloak
  .init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  .then(() =>
    bootstrapApplication(App, {
      providers: [
        provideRouter(routes),
        provideHttpClient(withInterceptors([tokenInterceptor])),
        { provide: LOCALE_ID, useValue: 'fr' },
      ],
    }),
  )
  .catch(() => {
    document.querySelector('.boot')!.textContent =
      'Connexion impossible : vérifiez que Keycloak est démarré (http://localhost:8180), puis rechargez la page.';
  });
