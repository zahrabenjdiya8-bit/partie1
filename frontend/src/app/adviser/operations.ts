import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Account, Api, OperationType, accountLabel, errorMessage } from '../core/api';

@Component({
  selector: 'app-operations',
  imports: [FormsModule, DecimalPipe],
  template: `
    <h1>Saisir une opération</h1>
    @if (done()) { <p class="notice ok" role="status">{{ done() }}</p> }
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }
    <section class="panel">
      <form #form="ngForm" (ngSubmit)="form.valid && submit()">
        <label>Compte
          <select name="account" [(ngModel)]="accountId" required>
            @for (a of accounts(); track a.id) {
              <option [value]="a.id">Client {{ a.customerId }} · {{ label(a.type) }} · {{ a.balance | number: '1.2-2' }} MAD</option>
            }
          </select>
        </label>
        <label>Type
          <select name="type" [(ngModel)]="type"><option value="CREDIT">Crédit</option><option value="DEBIT">Débit</option></select>
        </label>
        <label>Montant (MAD) <input type="number" name="amount" [(ngModel)]="amount" required min="0.01" step="0.01"></label>
        <label>Libellé <input name="label" [(ngModel)]="text" required maxlength="200"></label>
        <button type="submit" [disabled]="form.invalid || busy()">Enregistrer</button>
      </form>
    </section>
  `,
})
export class Operations {
  private readonly api = inject(Api);
  protected readonly label = accountLabel;
  protected accountId = '';
  protected type: OperationType = 'CREDIT';
  protected amount: number | null = null;
  protected text = '';
  protected readonly accounts = signal<Account[]>([]);
  protected readonly busy = signal(false);
  protected readonly done = signal('');
  protected readonly error = signal('');

  constructor() { this.load(); }

  private load(): void {
    this.api.accounts().subscribe({ next: (list) => this.accounts.set(list), error: (e) => this.error.set(errorMessage(e)) });
  }

  protected submit(): void {
    this.busy.set(true);
    this.done.set('');
    this.error.set('');
    this.api.recordOperation(this.accountId, this.type, this.amount!, this.text).subscribe({
      next: () => { this.busy.set(false); this.done.set('Opération enregistrée.'); this.load(); },
      error: (e) => { this.busy.set(false); this.error.set(errorMessage(e)); },
    });
  }
}
