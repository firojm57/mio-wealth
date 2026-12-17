import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Saving, SavingRequest } from '../models/saving.model';
import { BalanceService } from './balance.service';

@Injectable({ providedIn: 'root' })
export class SavingService {
  private readonly http = inject(HttpClient);
  private readonly balanceService = inject(BalanceService);
  private readonly url = `${environment.apiPrefix}/savings`;

  readonly savings = signal<Saving[]>([]);
  readonly total = computed(() => this.savings().reduce((sum, s) => sum + s.amount, 0));

  loadSavings(): Observable<Saving[]> {
    return this.http.get<Saving[]>(this.url).pipe(tap(list => this.savings.set(list)));
  }

  createSaving(body: SavingRequest): Observable<Saving> {
    return this.http.post<Saving>(this.url, body).pipe(tap(() => this.refresh()));
  }

  updateSaving(id: string, body: SavingRequest): Observable<Saving> {
    return this.http.put<Saving>(`${this.url}/${id}`, body).pipe(tap(() => this.refresh()));
  }

  deleteSaving(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(tap(() => this.refresh()));
  }

  /** Savings are part of total assets, so the balance summary changes with them. */
  private refresh(): void {
    this.loadSavings().subscribe();
    this.balanceService.loadSummary().subscribe();
  }
}
