import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, JobResult, errorMessage } from '../core/api';

const previousMonth = () => {
  const now = new Date();
  const date = new Date(now.getFullYear(), now.getMonth() - 1, 1);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
};

@Component({
  selector: 'app-statement-job',
  imports: [FormsModule],
  template: `
    <h1>Relevés mensuels</h1>
    <p>Les relevés du mois précédent sont générés automatiquement le 1<sup>er</sup> de chaque mois. Vous pouvez aussi lancer le traitement ici.</p>
    <section class="panel">
      <form #form="ngForm" (ngSubmit)="form.valid && run()">
        <label>Mois <input type="month" name="month" [(ngModel)]="month" [max]="max" required pattern="\\d{4}-\\d{2}"></label>
        <button type="submit" [disabled]="form.invalid || busy()">{{ busy() ? 'Génération…' : 'Générer les relevés' }}</button>
      </form>
    </section>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }
    @if (result(); as r) {
      <p class="notice ok" role="status">{{ r.month }} : {{ r.accountsRead }} comptes actifs, {{ r.created }} relevés créés, {{ r.alreadyExisting }} déjà existants.</p>
    }
  `,
})
export class StatementJob {
  private readonly api = inject(Api);
  protected readonly max = previousMonth();
  protected month = this.max;
  protected readonly busy = signal(false);
  protected readonly result = signal<JobResult | null>(null);
  protected readonly error = signal('');

  protected run(): void {
    this.busy.set(true);
    this.error.set('');
    this.result.set(null);
    this.api.generateStatements(this.month).subscribe({
      next: (r) => { this.busy.set(false); this.result.set(r); },
      error: (e) => { this.busy.set(false); this.error.set(errorMessage(e)); },
    });
  }
}
