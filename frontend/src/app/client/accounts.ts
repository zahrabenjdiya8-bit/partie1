import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Account, Api, Operation, accountLabel, errorMessage } from '../core/api';
import { Auth } from '../core/auth';

@Component({
  selector: 'app-accounts',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Mes comptes</h1>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }
    <div class="choices">
      @for (a of accounts(); track a.id) {
        <button type="button" class="choice" [class.selected]="a.id === selected()" [attr.aria-pressed]="a.id === selected()" (click)="open(a.id)">
          <span>{{ label(a.type) }}</span><strong>{{ a.balance | number: '1.2-2' }} MAD</strong>
        </button>
      }
    </div>
    @if (selected()) {
      <h2>Opérations</h2>
      <div class="table"><table>
        <thead><tr><th>Date</th><th>Libellé</th><th class="num">Débit</th><th class="num">Crédit</th></tr></thead>
        <tbody>
          @for (o of operations(); track o.id) {
            <tr><td>{{ o.date | date: 'dd/MM/yyyy' }}</td><td>{{ o.label }}</td>
              <td class="num">{{ o.type === 'DEBIT' ? (o.amount | number: '1.2-2') : '' }}</td>
              <td class="num">{{ o.type === 'CREDIT' ? (o.amount | number: '1.2-2') : '' }}</td></tr>
          } @empty { <tr><td colspan="4">Aucune opération sur ce compte.</td></tr> }
        </tbody>
      </table></div>
    }
  `,
})
export class Accounts {
  private readonly api = inject(Api);
  protected readonly label = accountLabel;
  protected readonly accounts = signal<Account[]>([]);
  protected readonly operations = signal<Operation[]>([]);
  protected readonly selected = signal('');
  protected readonly error = signal('');

  constructor() {
    const id = inject(Auth).customerId;
    if (id === undefined) { this.error.set("Votre compte n'est rattaché à aucun client E-Bank."); return; }
    this.api.customerAccounts(id).subscribe({
      next: (list) => { this.accounts.set(list); if (list.length) this.open(list[0].id); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  protected open(id: string): void {
    this.selected.set(id);
    this.operations.set([]);
    this.api.operations(id).subscribe({
      next: (list) => { if (this.selected() === id) this.operations.set(list); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
