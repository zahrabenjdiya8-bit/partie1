import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, Credit, errorMessage } from '../core/api';
import { StatusBadge } from '../core/status-badge';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe, StatusBadge],
  template: `
    <h1>Mes demandes de crédit</h1>

    @if (deposited(); as reference) {
      <p class="notice ok" role="status">Demande enregistrée. Votre référence : <strong>{{ reference }}</strong></p>
    }
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }

    <section class="panel">
      <h2>Nouvelle demande</h2>
      @if (!confirming()) {
        <form #form="ngForm" (ngSubmit)="form.valid && review()">
          <label>Montant (MAD)
            <input type="number" name="amount" [(ngModel)]="amount" required min="1000" max="1000000" step="0.01">
          </label>
          <label>Durée (mois)
            <input type="number" name="months" [(ngModel)]="months" required min="6" max="300" step="1">
          </label>
          <button type="submit" [disabled]="form.invalid">Vérifier la demande</button>
          <p class="hint">De 1 000 à 1 000 000 MAD, sur 6 à 300 mois.</p>
        </form>
      } @else {
        <p>Vous demandez <strong>{{ amount | number: '1.2-2' }} MAD</strong> sur <strong>{{ months }} mois</strong>.</p>
        <div class="actions">
          <button type="button" (click)="submit()" [disabled]="busy()">Confirmer le dépôt</button>
          <button type="button" class="secondary" (click)="confirming.set(false)" [disabled]="busy()">Modifier</button>
        </div>
      }
    </section>

    <div class="title-row"><h2>Suivi</h2><button type="button" class="secondary" (click)="load()">Actualiser</button></div>
    @if (credits(); as list) {
      <div class="table"><table>
        <thead><tr><th>Référence</th><th>Déposée le</th><th>Canal</th><th class="num">Montant</th><th class="num">Durée</th><th>Statut</th><th>Motif</th></tr></thead>
        <tbody>
          @for (c of list; track c.reference) {
            <tr>
              <td class="code">{{ c.reference }}</td><td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ c.channel === 'TELEGRAM' ? 'Telegram' : 'Site web' }}</td>
              <td class="num">{{ c.amount | number: '1.2-2' }}</td><td class="num">{{ c.durationMonths }} mois</td>
              <td><app-status [status]="c.status" [label]="c.statusLabel" /></td><td>{{ c.decisionReason ?? '' }}</td>
            </tr>
          } @empty { <tr><td colspan="7">Aucune demande pour le moment.</td></tr> }
        </tbody>
      </table></div>
    }
  `,
})
export class Credits {
  private readonly api = inject(Api);
  protected amount: number | null = null;
  protected months: number | null = null;
  protected readonly credits = signal<Credit[] | null>(null);
  protected readonly confirming = signal(false);
  protected readonly busy = signal(false);
  protected readonly deposited = signal('');
  protected readonly error = signal('');

  constructor() { this.load(); }

  protected load(): void {
    this.api.myCredits().subscribe({
      next: (list) => this.credits.set(list),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  protected review(): void {
    this.deposited.set('');
    this.error.set('');
    this.confirming.set(true);
  }

  protected submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.api.submitCredit(this.amount!, this.months!).subscribe({
      next: (credit) => {
        this.busy.set(false);
        this.confirming.set(false);
        this.amount = this.months = null;
        this.deposited.set(credit.reference);
        this.load();
      },
      error: (e) => { this.busy.set(false); this.error.set(errorMessage(e)); },
    });
  }
}
