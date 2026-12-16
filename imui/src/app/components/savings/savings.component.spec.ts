import { TestBed, ComponentFixture } from '@angular/core/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEnIn from '@angular/common/locales/en-IN';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { SavingsComponent } from './savings.component';
import { Saving } from '../../models/saving.model';

registerLocaleData(localeEnIn);

const saving = (id: string, name: string, amount: number): Saving => ({
  id, name, categoryCode: 'PPF', categoryName: 'PPF', amount, interestRate: 7.1,
  savingDate: '2026-01-01', maturityDate: null, remarks: null, tags: null
});

describe('SavingsComponent', () => {
  let fixture: ComponentFixture<SavingsComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  function render(list: Saving[], income: number, expense: number): void {
    http.expectOne(r => r.url.endsWith('/savings')).flush(list);
    http.expectOne(r => r.url.includes('/categories')).flush([{ code: 'PPF', name: 'PPF', domain: 'SAVING' }]);
    http.expectOne(r => r.url.includes('/summary') && r.params.has('month'))
      .flush({ totalIncome: income, totalExpense: expense, netCashFlow: income - expense, savingsRate: 0, totalTransfer: 0, expenseByCategory: [] });
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SavingsComponent, TranslateModule.forRoot()],
      providers: [{ provide: LOCALE_ID, useValue: 'en-IN' }, provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    fixture = TestBed.createComponent(SavingsComponent);
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  it('shows an empty state with an Add button and links to Cash Flow when nothing was saved this month', () => {
    render([], 0, 0);
    expect(el.textContent).toContain('SAVINGS.EMPTY_TITLE');
    expect(el.querySelector('[data-testid="savings-total"]')?.textContent?.trim()).toBe('₹0');
    expect(el.querySelector('a[href="/cash-flow"]')).toBeTruthy();
    (el.querySelector('[data-testid="empty-add"]') as HTMLButtonElement).click();
    expect(fixture.componentInstance.isFormOpen()).toBe(true);
  });

  it('lists two accounts with their total and what was saved this month', () => {
    render([saving('1', 'SBI PPF', 200000), saving('2', 'HDFC FD', 300000)], 90000, 60000);
    expect(el.textContent).toContain('SBI PPF');
    expect(el.textContent).toContain('HDFC FD');
    expect(el.querySelector('[data-testid="savings-total"]')?.textContent?.trim()).toBe('₹5,00,000');
    expect(el.querySelector('[data-testid="saved-this-month"]')?.textContent?.trim()).toBe('₹30,000');
    expect(el.textContent).not.toContain('SAVINGS.EMPTY_TITLE');
  });

  it('rejects a future date and a blank name before calling the server', () => {
    render([], 0, 0);
    const c = fixture.componentInstance;
    c.openForm();
    c.formData = { ...c.formData, name: ' ', amount: 100, savingDate: '2999-01-01' };
    c.save();
    expect(c.isValid()).toBe(false);
    http.expectNone(r => r.method === 'POST');
  });
});
