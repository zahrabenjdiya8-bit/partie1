import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap, tap, timer } from 'rxjs';
import { Api, PeriodStats, errorMessage } from '../core/api';

const REFRESH_MS = 3000;

@Component({
  selector: 'app-analytics',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Opérations en direct</h1>
    <div class="title-row">
      <div class="segmented" role="group" aria-label="Période">
        <button type="button" [attr.aria-pressed]="granularity() === 'DAY'" (click)="granularity.set('DAY')">Par jour</button>
        <button type="button" [attr.aria-pressed]="granularity() === 'MONTH'" (click)="granularity.set('MONTH')">Par mois</button>
      </div>
      @if (updatedAt()) { <span class="hint">Mis à jour à {{ updatedAt() | date: 'HH:mm:ss' }}, automatiquement</span> }
    </div>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }

    <dl class="figures">
      <div><dt>Opérations</dt><dd>{{ totals().operations }}</dd></div>
      <div><dt>Total des débits (MAD)</dt><dd>{{ totals().debits | number: '1.2-2' }}</dd></div>
      <div><dt>Total des crédits (MAD)</dt><dd>{{ totals().credits | number: '1.2-2' }}</dd></div>
    </dl>

    <div class="table"><table>
      <thead><tr><th>Période</th><th>Compte</th><th class="num">Opérations</th><th class="num">Débits</th><th class="num">Crédits</th></tr></thead>
      <tbody>
        @for (s of stats(); track s.period + s.accountId) {
          <tr><td>{{ s.period }}</td><td class="code" [title]="s.accountId">{{ s.accountId.slice(0, 8) }}</td><td class="num">{{ s.operations }}</td>
            <td class="num">{{ s.totalDebits | number: '1.2-2' }}</td><td class="num">{{ s.totalCredits | number: '1.2-2' }}</td></tr>
        } @empty { <tr><td colspan="5">Aucune opération analysée pour le moment.</td></tr> }
      </tbody>
    </table></div>
  `,
})
export class Analytics {
  private readonly api = inject(Api);
  protected readonly granularity = signal<'DAY' | 'MONTH'>('DAY');
  protected readonly stats = signal<PeriodStats[]>([]);
  protected readonly updatedAt = signal<Date | null>(null);
  protected readonly error = signal('');
  protected readonly totals = computed(() =>
    this.stats().reduce(
      (t, s) => ({ operations: t.operations + s.operations, debits: t.debits + s.totalDebits, credits: t.credits + s.totalCredits }),
      { operations: 0, debits: 0, credits: 0 },
    ),
  );

  constructor() {
    toObservable(this.granularity)
      .pipe(
        switchMap((g) =>
          timer(0, REFRESH_MS).pipe(
            switchMap(() =>
              this.api.analytics(g).pipe(
                tap(() => { this.error.set(''); this.updatedAt.set(new Date()); }),
                catchError((e) => { this.error.set(errorMessage(e)); return of(null); }),
              ),
            ),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((stats) => { if (stats) this.stats.set(stats); });
  }
}
