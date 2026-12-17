import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BalanceService } from './balance.service';

describe('BalanceService', () => {
  it('updates a debt, then reloads the debts and the summary', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const service = TestBed.inject(BalanceService);
    const http = TestBed.inject(HttpTestingController);
    const body = { name: 'Home loan', categoryCode: 'HOME_LOAN', amount: 3420000, interestRate: 8.5 };

    service.updateLiability('d1', body).subscribe();
    const put = http.expectOne(r => r.method === 'PUT' && r.url.endsWith('/balance/liabilities/d1'));
    expect(put.request.body).toEqual(body);
    put.flush({});
    http.expectOne(r => r.method === 'GET' && r.url.endsWith('/balance/liabilities')).flush([]);
    http.expectOne(r => r.url.endsWith('/balance/summary')).flush({ totalAssets: 0, totalLiabilities: 3420000, netWorth: -3420000, equityRatio: 0, assetsByCategory: [] });
    expect(service.totalLiabilities()).toBe(3420000);
    http.verify();
  });
});
