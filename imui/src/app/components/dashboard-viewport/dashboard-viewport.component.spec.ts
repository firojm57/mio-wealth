import { TestBed, ComponentFixture } from '@angular/core/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEnIn from '@angular/common/locales/en-IN';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule } from '@ngx-translate/core';
import { DashboardViewportComponent } from './dashboard-viewport.component';

registerLocaleData(localeEnIn);

describe('DashboardViewportComponent', () => {
  let fixture: ComponentFixture<DashboardViewportComponent>;
  let http: HttpTestingController;

  const text = (id: string) => (fixture.nativeElement as HTMLElement).querySelector(`[data-testid="${id}"]`)?.textContent?.trim();

  function respond(seeded: boolean) {
    http.expectOne('/api/v1/balance/summary').flush(seeded
      ? { totalAssets: 1000000, totalLiabilities: 250000, netWorth: 750000, equityRatio: 75,
          assetsByCategory: [{ code: 'MUTUAL_FUNDS', name: 'Mutual Funds', amount: 750000 }, { code: 'PPF', name: 'PPF', amount: 250000 }] }
      : { totalAssets: 0, totalLiabilities: 0, netWorth: 0, equityRatio: 0, assetsByCategory: [] });
    http.expectOne('/api/v1/investments/summary').flush({
      totalInvested: 0, currentPortfolioValue: seeded ? 750000 : 0, unrealizedProfitLoss: 0, unrealizedProfitLossPercentage: 0,
      realizedProfitLoss: 0, realizedProfitLossPercentage: 0, totalReturn: 0, totalReturnPercentage: 0, totalHoldingsCount: 0, activeHoldingsCount: 0, soldHoldingsCount: 0 });
    http.expectOne(r => r.url === '/api/v1/cash-flow/summary').flush({
      totalIncome: seeded ? 80000 : 0, totalExpense: seeded ? 50000 : 0, netCashFlow: seeded ? 30000 : 0, savingsRate: seeded ? 37.5 : 0,
      totalTransfer: 0, expenseByCategory: [] });
    http.expectOne(r => r.url === '/api/v1/cash-flow/trends').flush(seeded
      ? [{ month: '2026-11', income: 0, expense: 0, netCashFlow: 0 }, { month: '2026-12', income: 80000, expense: 50000, netCashFlow: 30000 }]
      : []);
    http.expectOne(r => r.url === '/api/v1/cash-flow/transactions').flush({ content: seeded
      ? [{ id: '1', transactionType: 'EXPENSE', title: 'Groceries', amount: 2500, transactionDate: '2026-12-16', categoryCode: 'FOOD_DINING', categoryName: 'Food & Dining' }]
      : [], pageNumber: 0, pageSize: 5, totalElements: 0, totalPages: 0, isLast: true });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardViewportComponent, TranslateModule.forRoot()],
      providers: [{ provide: LOCALE_ID, useValue: 'en-IN' }, provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    fixture = TestBed.createComponent(DashboardViewportComponent);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('asks for this month and the latest 5 entries', () => {
    const now = new Date();
    const summary = http.expectOne(r => r.url === '/api/v1/cash-flow/summary');
    expect(summary.request.params.get('year')).toBe(String(now.getFullYear()));
    expect(summary.request.params.get('month')).toBe(String(now.getMonth() + 1));
    expect(http.expectOne(r => r.url === '/api/v1/cash-flow/transactions').request.params.get('size')).toBe('5');
    http.match(() => true);
  });

  it('shows the user figures with Indian grouping', () => {
    respond(true);
    expect(text('net-worth')).toBe('₹7,50,000');
    expect(text('total-assets')).toBe('₹10,00,000');
    expect(text('total-debts')).toBe('₹2,50,000');
    expect(text('saved')).toBe('₹30,000');
    expect(text('savings-rate')).toBe('37.5%');
    expect(text('recent')).toContain('Groceries');
    expect(text('recent')).toContain('-₹2,500');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Mutual Funds');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('75%');
  });

  it('shows ₹0 and empty states for a new user', () => {
    respond(false);
    expect(text('net-worth')).toBe('₹0');
    const empty = (fixture.nativeElement as HTMLElement).querySelector('[data-testid="no-assets"] a');
    expect(empty?.getAttribute('href')).toBe('/investments');
  });

  it('has no button without an action', () => {
    respond(true);
    expect((fixture.nativeElement as HTMLElement).querySelectorAll('button').length).toBe(0);
  });
});
