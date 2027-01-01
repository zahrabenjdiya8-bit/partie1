import { HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';
import { GATEWAY_URL, KEYCLOAK_CONFIG } from './config';

export type Role = 'CLIENT' | 'CONSEILLER';

export const keycloak = new Keycloak(KEYCLOAK_CONFIG);

@Injectable({ providedIn: 'root' })
export class Auth {
  readonly name: string = keycloak.tokenParsed?.['name'] ?? keycloak.tokenParsed?.['preferred_username'] ?? '';
  readonly customerId: number | undefined = keycloak.tokenParsed?.['customer_id'];

  has(role: Role): boolean {
    return ((keycloak.tokenParsed?.['roles'] as string[] | undefined) ?? []).includes(role);
  }

  logout(): void {
    void keycloak.logout({ redirectUri: window.location.origin });
  }
}

/** Joint le jeton aux seuls appels de la gateway, en le renouvelant s'il expire bientôt. */
export const tokenInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(GATEWAY_URL + '/')) return next(request);
  const fresh = keycloak.updateToken(30).catch(async (error) => {
    await keycloak.login();
    throw error;
  });
  return from(fresh).pipe(
    switchMap(() => next(request.clone({ setHeaders: { Authorization: `Bearer ${keycloak.token}` } }))),
  );
};

/** Confort de navigation uniquement : les droits sont appliqués par les microservices. */
export const roleGuard =
  (role: Role): CanActivateFn =>
  () =>
    inject(Auth).has(role) || inject(Router).createUrlTree(['/']);
