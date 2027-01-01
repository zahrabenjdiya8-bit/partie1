import { Component, input } from '@angular/core';
import { CreditStatus } from './api';

@Component({
  selector: 'app-status',
  template: `<span class="badge" [class.ok]="status() === 'ACCEPTEE'" [class.ko]="status() === 'REFUSEE'">{{ label() }}</span>`,
})
export class StatusBadge {
  readonly status = input.required<CreditStatus>();
  readonly label = input.required<string>();
}
