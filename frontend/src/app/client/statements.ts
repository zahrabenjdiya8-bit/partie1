import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, Statement, accountLabel, errorMessage } from '../core/api';

@Component({
  selector: 'app-statements',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Mes relevés</h1>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }
    @for (s of statements(); track s.id) {
      <details class="panel">
        <summary><strong>{{ s.month + '-01' | date: 'MMMM yyyy' }}</strong> · Compte {{ label(s.accountType).toLowerCase() }}
          <span class="right">Solde de clôture : {{ s.closingBalance | number: '1.2-2' }} MAD</span></summary>
        <div class="table"><table>
          <thead><tr><th>Date</th><th>Libellé</th><th class="num">Débit</th><th class="num">Crédit</th></tr></thead>
          <tbody>
            <tr class="total"><td></td><td>Solde d'ouverture</td><td></td><td class="num">{{ s.openingBalance | number: '1.2-2' }}</td></tr>
            @for (l of s.lines; track $index) {
              <tr><td>{{ l.date | date: 'dd/MM/yyyy' }}</td><td>{{ l.label }}</td>
                <td class="num">{{ l.debit ? (l.debit | number: '1.2-2') : '' }}</td>
                <td class="num">{{ l.credit ? (l.credit | number: '1.2-2') : '' }}</td></tr>
            }
            <tr class="total"><td></td><td>Totaux</td><td class="num">{{ s.totalDebits | number: '1.2-2' }}</td><td class="num">{{ s.totalCredits | number: '1.2-2' }}</td></tr>
            <tr class="total"><td></td><td>Solde de clôture</td><td></td><td class="num">{{ s.closingBalance | number: '1.2-2' }}</td></tr>
          </tbody>
        </table></div>
        <button type="button" (click)="download(s)">Télécharger le PDF</button>
      </details>
    } @empty { @if (loaded()) { <p>Aucun relevé disponible pour le moment.</p> } }
  `,
})
export class Statements {
  private readonly api = inject(Api);
  protected readonly label = accountLabel;
  protected readonly statements = signal<Statement[]>([]);
  protected readonly loaded = signal(false);
  protected readonly error = signal('');

  constructor() {
    this.api.myStatements().subscribe({
      next: (list) => { this.statements.set(list); this.loaded.set(true); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  protected download(s: Statement): void {
    this.api.statementPdf(s.id).subscribe({
      next: (pdf) => {
        const url = URL.createObjectURL(pdf);
        const link = Object.assign(document.createElement('a'), {
          href: url, download: `releve-${s.month}-${accountLabel(s.accountType).toLowerCase()}.pdf`,
        });
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => this.error.set('Téléchargement impossible. Réessayez.'),
    });
  }
}
