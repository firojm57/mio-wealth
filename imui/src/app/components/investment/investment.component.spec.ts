import { TestBed, ComponentFixture } from '@angular/core/testing';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEnIn from '@angular/common/locales/en-IN';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule } from '@ngx-translate/core';
import { InvestmentComponent } from './investment.component';
import { DashboardService } from '../../services/dashboard.service';
import { InvestmentService } from '../../services/investment.service';
import { InvestmentHolding } from '../../models/investment.model';

registerLocaleData(localeEnIn);

const holding = (over: Partial<InvestmentHolding>): InvestmentHolding => ({
  id: '1', name: 'Stock', categoryCode: 'STOCKS', categoryName: 'Stocks', quantity: 1, unitPrice: 1000, buyingPrice: 1000,
  percentChange: 0, investmentDate: '2026-09-01', sold: false, sellingPrice: null, soldDate: null,
  currentValue: 1000, gain: 0, gainPercentage: 0, ...over
});

describe('InvestmentComponent', () => {
  let component: InvestmentComponent;
  let fixture: ComponentFixture<InvestmentComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [InvestmentComponent, TranslateModule.forRoot()],
      providers: [
        { provide: LOCALE_ID, useValue: 'en-IN' },
        DashboardService,
        InvestmentService,
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(InvestmentComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the Investment component', () => {
    expect(component).toBeTruthy();
  });

  it('should render empty state when no holdings exist', async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('table')).toBeNull();
    expect(compiled.textContent).toContain('No investment records found');
  });

  it('should render table rows for each holding when present', async () => {
    const service = TestBed.inject(InvestmentService);
    service.holdings.set([
      holding({ id: '1', name: 'Stock 1' }),
      holding({ id: '2', name: 'Stock 2' })
    ]);
    fixture.detectChanges();
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelectorAll('tbody tr').length).toBe(2);
  });

  it('accepts and shows fractional units', async () => {
    TestBed.inject(InvestmentService).holdings.set([
      holding({ buyingPrice: 1234.5, quantity: 12.345, unitPrice: 100, currentValue: 1234.5 })
    ]);
    component.isFormOpen.set(true);
    fixture.detectChanges();
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('12.345 units');
    const quantity = Array.from(compiled.querySelectorAll<HTMLInputElement>('input[type=number]'))
      .find(input => input.step === 'any');
    expect(quantity?.min).toBe('0.00000001');
  });

  it('shows a field error and sends nothing when the total cost is too large', async () => {
    const http = TestBed.inject(HttpTestingController);
    component.isFormOpen.set(true);
    Object.assign(component.formData, { assetName: 'Gold', categoryCode: 'GOLD', buyingPrice: 10_000_000_000_000 });
    component.saveInvestment();
    fixture.detectChanges();
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('under ₹10 lakh crore');
    http.expectNone(r => r.method === 'POST');
  });

  it('leaves an empty unit price to the server, which works it out from the total', () => {
    const http = TestBed.inject(HttpTestingController);
    Object.assign(component.formData, { assetName: 'Index fund', categoryCode: 'STOCKS', buyingPrice: 100000, quantity: 12.345, unitPrice: 0 });
    component.saveInvestment();
    const body = http.expectOne(r => r.method === 'POST').request.body;
    expect(body.quantity).toBe(12.345);
    expect(body.unitPrice).toBeUndefined();
  });

  it('should render Unrealized and Realized Profit / Loss cards with positive values', async () => {
    const service = TestBed.inject(InvestmentService);
    service.summary.set({
      totalInvested: 10000,
      currentPortfolioValue: 12500,
      unrealizedProfitLoss: 2500,
      unrealizedProfitLossPercentage: 25.0,
      realizedProfitLoss: 1500,
      realizedProfitLossPercentage: 15.0,
      totalReturn: 4000,
      totalReturnPercentage: 20.0,
      totalHoldingsCount: 5,
      activeHoldingsCount: 3,
      soldHoldingsCount: 2
    });
    fixture.detectChanges();
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    const cards = compiled.querySelectorAll('.grid > div');
    expect(cards.length).toBe(4);

    // Card 3: Unrealized Profit / Loss
    const card3Text = cards[2].textContent ?? '';
    expect(card3Text).toContain('Unrealized Profit / Loss');
    expect(card3Text).toContain('+25.00%');
    expect(card3Text).toContain('Profitable');

    // Card 4: Realized Profit / Loss
    const card4Text = cards[3].textContent ?? '';
    expect(card4Text).toContain('Realized Profit / Loss');
    expect(card4Text).toContain('+15.00%');
    expect(card4Text).toContain('Profitable');
  });

  it('should render deficit styling when unrealized and realized profit/loss are negative', async () => {
    const service = TestBed.inject(InvestmentService);
    service.summary.set({
      totalInvested: 10000,
      currentPortfolioValue: 8000,
      unrealizedProfitLoss: -2000,
      unrealizedProfitLossPercentage: -20.0,
      realizedProfitLoss: -500,
      realizedProfitLossPercentage: -5.0,
      totalReturn: -2500,
      totalReturnPercentage: -16.67,
      totalHoldingsCount: 3,
      activeHoldingsCount: 2,
      soldHoldingsCount: 1
    });
    fixture.detectChanges();
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    const cards = compiled.querySelectorAll('.grid > div');

    // Card 3: Unrealized Profit / Loss
    const card3Text = cards[2].textContent ?? '';
    expect(card3Text).toContain('Unrealized Profit / Loss');
    expect(card3Text).toContain('-20.00%');
    expect(card3Text).toContain('Deficit');

    // Card 4: Realized Profit / Loss
    const card4Text = cards[3].textContent ?? '';
    expect(card4Text).toContain('Realized Profit / Loss');
    expect(card4Text).toContain('-5.00%');
    expect(card4Text).toContain('Deficit');
  });

  it('shows each row gain and the total return for a held and sold mix', async () => {
    const service = TestBed.inject(InvestmentService);
    service.holdings.set([
      holding({ id: 'a', name: 'Held A', buyingPrice: 100000, percentChange: 10, currentValue: 110000, gain: 10000, gainPercentage: 10 }),
      holding({ id: 'b', name: 'Sold B', buyingPrice: 50000, sold: true, sellingPrice: 60000, currentValue: null, gain: 10000, gainPercentage: 20 })
    ]);
    service.summary.set({
      totalInvested: 100000, currentPortfolioValue: 110000, unrealizedProfitLoss: 10000, unrealizedProfitLossPercentage: 10,
      realizedProfitLoss: 10000, realizedProfitLossPercentage: 20, totalReturn: 20000, totalReturnPercentage: 13.33,
      totalHoldingsCount: 2, activeHoldingsCount: 1, soldHoldingsCount: 1
    });
    fixture.detectChanges();
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    const text = compiled.textContent ?? '';
    expect(compiled.querySelector('[data-testid="total-return"]')?.textContent).toContain('+₹20,000 (+13.33%)');
    expect(text).toContain('₹1,10,000');
    expect(text).toContain('Sold: ₹60,000');
    expect(text).toContain('(+20.0%)');
  });

  it('has no sold toggle in the edit form', async () => {
    component.isFormOpen.set(true);
    fixture.detectChanges();
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Asset Sold / Liquidated?');
  });
});
