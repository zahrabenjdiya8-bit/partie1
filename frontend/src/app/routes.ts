import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { Auth, roleGuard } from './core/auth';
import { NoAccess } from './core/no-access';

const client = [roleGuard('CLIENT')];
const adviser = [roleGuard('CONSEILLER')];

export const routes: Routes = [
  {
    path: '', pathMatch: 'full', component: NoAccess,
    canActivate: [() => {
      const auth = inject(Auth), router = inject(Router);
      if (auth.has('CONSEILLER')) return router.createUrlTree(['/demandes']);
      return auth.has('CLIENT') ? router.createUrlTree(['/credits']) : true;
    }],
  },
  { path: 'credits', canActivate: client, loadComponent: () => import('./client/credits').then((m) => m.Credits) },
  { path: 'comptes', canActivate: client, loadComponent: () => import('./client/accounts').then((m) => m.Accounts) },
  { path: 'releves', canActivate: client, loadComponent: () => import('./client/statements').then((m) => m.Statements) },
  { path: 'telegram', canActivate: client, loadComponent: () => import('./client/telegram').then((m) => m.Telegram) },
  { path: 'demandes', canActivate: adviser, loadComponent: () => import('./adviser/requests').then((m) => m.Requests) },
  { path: 'statistiques', canActivate: adviser, loadComponent: () => import('./adviser/analytics').then((m) => m.Analytics) },
  { path: 'operations', canActivate: adviser, loadComponent: () => import('./adviser/operations').then((m) => m.Operations) },
  { path: 'generation-releves', canActivate: adviser, loadComponent: () => import('./adviser/statement-job').then((m) => m.StatementJob) },
  { path: '**', redirectTo: '' },
];
