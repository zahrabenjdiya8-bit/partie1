import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, Credit, CreditDashboard, CreditStatus, errorMessage } from '../core/api';
import { StatusBadge } from '../core/status-badge';

@Component({
  selector: 'app-requests',
  imports: [FormsModule, DatePipe, DecimalPipe, StatusBadge],
  template: `
    <h1>Demandes de crédit</h1>
    <form class="filter" (ngSubmit)="load()">
      <label>Déposées du <input type="date" name="from" [(ngModel)]="from" [max]="to"></label>
      <label>au <input type="date" name="to" [(ngModel)]="to" [min]="from"></label>
      <button type="submit">Filtrer</button>
      <button type="button" class="secondary" (click)="from = to = ''; load()">Toutes les dates</button>
    </form>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }

    @if (dashboard(); as d) {
      <dl class="figures">
        <div><dt>En attente</dt><dd>{{ d.pending }}</dd></div>
        <div><dt>Acceptées</dt><dd>{{ d.accepted }}</dd></div>
        <div><dt>Refusées</dt><dd>{{ d.refused }}</dd></div>
        <div><dt>Délai moyen de décision</dt><dd>{{ delay(d.averageDecisionSeconds) }}</dd></div>
        <div><dt>Site web / Telegram</dt><dd>{{ d.fromAngular }} / {{ d.fromTelegram }}</dd></div>
      </dl>
    }

    <div class="table"><table>
      <thead><tr><th>Référence</th><th>Client</th><th>Déposée le</th><th>Canal</th><th class="num">Montant</th><th class="num">Durée</th><th>Statut</th><th>Décision</th></tr></thead>
      <tbody>
        @for (c of credits(); track c.reference) {
          <tr>
            <td class="code">{{ c.reference }}</td><td>{{ c.customerName }}</td><td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td>{{ c.channel === 'TELEGRAM' ? 'Telegram' : 'Site web' }}</td>
            <td class="num">{{ c.amount | number: '1.2-2' }}</td><td class="num">{{ c.durationMonths }} mois</td>
            <td><app-status [status]="c.status" [label]="c.statusLabel" /></td>
            <td>
              @if (c.status === 'EN_ATTENTE') {
                <button type="button" class="secondary" (click)="select(c)">Traiter</button>
              } @else { {{ c.decisionReason }} }
            </td>
          </tr>
          @if (selected() === c.reference) {
            <tr class="decision"><td colspan="8">
              <label>Motif de la décision (obligatoire)
                <textarea name="reason" rows="2" maxlength="500" [(ngModel)]="reason"></textarea>
              </label>
              <div class="actions">
                <button type="button" [disabled]="!reason.trim() || busy()" (click)="decide(c, 'ACCEPTEE')">Accepter</button>
                <button type="button" class="danger" [disabled]="!reason.trim() || busy()" (click)="decide(c, 'REFUSEE')">Refuser</button>
                <button type="button" class="secondary" (click)="selected.set('')">Fermer</button>
              </div>
            </td></tr>
          }
        } @empty { <tr><td colspan="8">Aucune demande sur cette période.</td></tr> }
      </tbody>
    </table></div>
  `,
})
export class Requests {
  private readonly api = inject(Api);
  protected from = '';
  protected to = '';
  protected reason = '';
  protected readonly dashboard = signal<CreditDashboard | null>(null);
  protected readonly credits = signal<Credit[]>([]);
  protected readonly selected = signal('');
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  private readonly fail = (e: unknown) => { this.busy.set(false); this.error.set(errorMessage(e)); };

  constructor() { this.load(); }

  protected load(): void {
    this.error.set('');
    const period = { from: this.from, to: this.to };
    this.api.dashboard(period).subscribe({ next: (d) => this.dashboard.set(d), error: this.fail });
    this.api.credits(period).subscribe({ next: (list) => this.credits.set(list), error: this.fail });
  }

  protected select(c: Credit): void {
    this.reason = '';
    this.selected.set(c.reference);
  }

  protected decide(c: Credit, decision: CreditStatus): void {
    this.busy.set(true);
    this.api.decide(c.reference, decision, this.reason).subscribe({
      next: () => { this.busy.set(false); this.selected.set(''); this.load(); },
      error: this.fail,
    });
  }

  protected delay(seconds: number | null): string {
    if (seconds === null) return '–';
    if (seconds < 60) return `${seconds} s`;
    const minutes = Math.round(seconds / 60);
    if (minutes < 60) return `${minutes} min`;
    const hours = Math.floor(minutes / 60);
    return hours < 48 ? `${hours} h ${minutes % 60} min` : `${Math.floor(hours / 24)} j ${hours % 24} h`;
  }
}
