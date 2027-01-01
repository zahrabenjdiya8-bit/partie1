import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, TelegramCode, TelegramStatus, errorMessage } from '../core/api';

@Component({
  selector: 'app-telegram',
  imports: [DatePipe],
  template: `
    <h1>Mon compte Telegram</h1>
    @if (error()) { <p class="notice ko" role="alert">{{ error() }}</p> }
    @if (status(); as s) {
      <section class="panel">
        @if (s.linked) {
          <p>Associé depuis le {{ s.linkedAt | date: 'dd/MM/yyyy à HH:mm' }}. Vous pouvez déposer et suivre vos demandes depuis le chatbot.</p>
          <button type="button" class="secondary" (click)="unlink()">Dissocier Telegram</button>
        } @else if (code(); as c) {
          <p>Envoyez ce message au chatbot avant {{ c.expiresAt | date: 'HH:mm' }} :</p>
          <p class="link-code">/lier {{ c.code }}</p>
          <p class="hint">Ce code ne fonctionne qu'une fois. Ne le communiquez à personne.</p>
          <button type="button" (click)="refresh()">J'ai envoyé le code</button>
        } @else {
          <p>Associez Telegram pour déposer une demande de crédit et suivre son statut depuis le chatbot E-Bank.</p>
          <button type="button" (click)="generate()">Générer un code</button>
        }
      </section>
    }
  `,
})
export class Telegram {
  private readonly api = inject(Api);
  protected readonly status = signal<TelegramStatus | null>(null);
  protected readonly code = signal<TelegramCode | null>(null);
  protected readonly error = signal('');
  private readonly fail = (e: unknown) => this.error.set(errorMessage(e));

  constructor() { this.refresh(); }

  protected refresh(): void {
    this.error.set('');
    this.api.telegram().subscribe({
      next: (s) => {
        this.status.set(s);
        if (s.linked) this.code.set(null);
        else if (this.code()) this.error.set("Le chatbot n'a pas encore reçu ce code.");
      },
      error: this.fail,
    });
  }

  protected generate(): void {
    this.api.telegramCode().subscribe({ next: (c) => this.code.set(c), error: this.fail });
  }

  protected unlink(): void {
    this.api.unlinkTelegram().subscribe({ next: () => this.refresh(), error: this.fail });
  }
}
