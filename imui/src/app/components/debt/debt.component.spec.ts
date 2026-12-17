import { TestBed, ComponentFixture } from '@angular/core/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEnIn from '@angular/common/locales/en-IN';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule } from '@ngx-translate/core';
import { DebtComponent } from './debt.component';
import { LiabilityItem } from '../../models/balance.model';

registerLocaleData(localeEnIn);

const debt = (id: string, name: string, amount: number): LiabilityItem => ({
  id, name, domain: 'LIABILITY', categoryCode: 'HOME_LOAN', categoryName: 'Home Loan', amount, interestRate: 8.5
});

describe('DebtComponent', () => {
  let fixture: ComponentFixture<DebtComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  function render(list: LiabilityItem[]): void {
    const total = list.reduce((s, d) => s + d.amount, 0);
    http.expectOne(r => r.url.endsWith('/balance/liabilities')).flush(list);
    http.expectOne(r => r.url.endsWith('/balance/summary'))
      .flush({ totalAssets: 0, totalLiabilities: total, netWorth: -total, equityRatio: 0, assetsByCategory: [] });
    http.expectOne(r => r.url.includes('/categories')).flush([{ code: 'HOME_LOAN', name: 'Home Loan', domain: 'LIABILITY' }]);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DebtComponent, TranslateModule.forRoot()],
      providers: [{ provide: LOCALE_ID, useValue: 'en-IN' }, provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    fixture = TestBed.createComponent(DebtComponent);
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  it('shows ₹0 and an Add debt button when there are no debts', () => {
    render([]);
    expect(el.textContent).toContain('DEBT.EMPTY_TITLE');
    expect(el.querySelector('[data-testid="debt-total"]')?.textContent?.trim()).toBe('₹0');
    (el.querySelector('[data-testid="empty-add"]') as HTMLButtonElement).click();
    expect(fixture.componentInstance.isFormOpen()).toBe(true);
    expect(fixture.componentInstance.formData.categoryCode).toBe('HOME_LOAN');
  });

  it('lists two debts with their total', () => {
    render([debt('1', 'HDFC Home Loan', 3500000), debt('2', 'Car loan', 50000)]);
    expect(el.textContent).toContain('HDFC Home Loan');
    expect(el.textContent).toContain('Car loan');
    expect(el.textContent).toContain('8.5%');
    expect(el.querySelector('[data-testid="debt-total"]')?.textContent?.trim()).toBe('₹35,50,000');
  });

  it('rejects a zero amount and a rate over 100 before calling the server', () => {
    render([]);
    const c = fixture.componentInstance;
    c.openForm();
    c.formData = { ...c.formData, name: 'Loan', amount: 0, interestRate: 101 };
    c.save();
    expect(c.isValid()).toBe(false);
    http.expectNone(r => r.method === 'POST');
  });
});
