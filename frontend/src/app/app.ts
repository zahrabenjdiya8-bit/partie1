import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './core/auth';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header>
      <a routerLink="/" class="brand">E-Bank</a>
      <nav aria-label="Navigation principale">
        @for (link of links; track link.path) {
          <a [routerLink]="link.path" routerLinkActive="active" ariaCurrentWhenActive="page">{{ link.label }}</a>
        }
      </nav>
      <div class="user">
        <span>{{ auth.name }}</span>
        <button type="button" class="quiet" (click)="auth.logout()">Se déconnecter</button>
      </div>
    </header>
    <main><router-outlet /></main>
  `,
})
export class App {
  protected readonly auth = inject(Auth);
  protected readonly links = this.auth.has('CONSEILLER')
    ? [
        { path: '/demandes', label: 'Demandes de crédit' },
        { path: '/statistiques', label: 'Opérations en direct' },
        { path: '/operations', label: 'Saisir une opération' },
        { path: '/generation-releves', label: 'Relevés mensuels' },
      ]
    : [
        { path: '/credits', label: 'Mes crédits' },
        { path: '/comptes', label: 'Mes comptes' },
        { path: '/releves', label: 'Mes relevés' },
        { path: '/telegram', label: 'Telegram' },
      ];
}
