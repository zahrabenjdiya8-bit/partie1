import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { GATEWAY_URL } from './config';

export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface Credit {
  reference: string; customerId: number; customerName: string; amount: number; durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM'; status: CreditStatus; statusLabel: string;
  createdAt: string; decidedAt: string | null; decisionReason: string | null;
}
export interface CreditDashboard {
  total: number; pending: number; accepted: number; refused: number;
  fromAngular: number; fromTelegram: number; averageDecisionSeconds: number | null;
}
export interface Account { id: string; type: string; balance: number; customerId: number; }
export type OperationType = 'DEBIT' | 'CREDIT';
export interface Operation { id: string; type: OperationType; amount: number; label: string; date: string; }
export interface PeriodStats {
  accountId: string; period: string; operations: number; totalDebits: number; totalCredits: number;
}
export interface Statement {
  id: string; accountId: string; month: string; customerId: number; accountType: string; openingBalance: number;
  totalDebits: number; totalCredits: number; closingBalance: number;
  lines: { date: string; label: string; debit: number; credit: number }[];
}
export interface JobResult { month: string; accountsRead: number; created: number; alreadyExisting: number; }
export interface TelegramStatus { linked: boolean; linkedAt: string | null; }
export interface TelegramCode { code: string; expiresAt: string; }

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);
  private readonly base = GATEWAY_URL + '/api';

  submitCredit = (amount: number, durationMonths: number) =>
    this.http.post<Credit>(`${this.base}/credits`, { amount, durationMonths });
  myCredits = () => this.http.get<Credit[]>(`${this.base}/credits/mine`);
  credits = (filter: Period) => this.http.get<Credit[]>(`${this.base}/credits`, { params: clean(filter) });
  dashboard = (filter: Period) =>
    this.http.get<CreditDashboard>(`${this.base}/credits/dashboard`, { params: clean(filter) });
  decide = (reference: string, decision: CreditStatus, reason: string) =>
    this.http.post<Credit>(`${this.base}/credits/${reference}/decision`, { decision, reason });

  telegram = () => this.http.get<TelegramStatus>(`${this.base}/credits/telegram`);
  telegramCode = () => this.http.post<TelegramCode>(`${this.base}/credits/telegram/code`, null);
  unlinkTelegram = () => this.http.delete<void>(`${this.base}/credits/telegram`);

  accounts = () => this.http.get<Account[]>(`${this.base}/accounts`);
  customerAccounts = (id: number) => this.http.get<Account[]>(`${this.base}/accounts/customer/${id}`);
  operations = (accountId: string) => this.http.get<Operation[]>(`${this.base}/accounts/${accountId}/operations`);
  recordOperation = (accountId: string, type: OperationType, amount: number, label: string) =>
    this.http.post<Operation>(`${this.base}/accounts/${accountId}/operations`, { type, amount, label });
  analytics = (granularity: 'DAY' | 'MONTH') =>
    this.http.get<PeriodStats[]>(`${this.base}/analytics/operations`, { params: { granularity } });

  myStatements = () => this.http.get<Statement[]>(`${this.base}/statements/mine`);
  statementPdf = (id: string) => this.http.get(`${this.base}/statements/${id}/pdf`, { responseType: 'blob' });
  generateStatements = (month: string) =>
    this.http.post<JobResult>(`${this.base}/statements/generate`, null, { params: { month } });
}

export interface Period { from: string; to: string; }

const clean = (filter: Period) =>
  Object.fromEntries(Object.entries(filter).filter(([, value]) => value)) as Record<string, string>;

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0 || error.status === 503 && !error.error?.detail)
      return 'Service momentanément indisponible. Réessayez dans quelques instants.';
    if (error.status === 403) return "Vous n'avez pas le droit d'effectuer cette action.";
    if (typeof error.error?.detail === 'string') return error.error.detail;
  }
  return 'Une erreur est survenue. Réessayez.';
}

export const accountLabel = (type: string) => (type === 'SAVINGS' ? 'Épargne' : 'Courant');
