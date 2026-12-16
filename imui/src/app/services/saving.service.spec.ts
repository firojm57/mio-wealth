import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { SavingService } from './saving.service';
import { Saving, SavingRequest } from '../models/saving.model';

const saving = (id: string, amount: number): Saving => ({
  id, name: id, categoryCode: 'PPF', categoryName: 'PPF', amount, interestRate: null,
  savingDate: '2026-01-01', maturityDate: null, remarks: null, tags: null
});

describe('SavingService', () => {
  let service: SavingService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(SavingService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the list and totals it', () => {
    service.loadSavings().subscribe();
    http.expectOne(r => r.url.endsWith('/savings')).flush([saving('a', 200000.5), saving('b', 300000)]);
    expect(service.savings().length).toBe(2);
    expect(service.total()).toBe(500000.5);
  });

  it('reloads the list and the balance summary after a change', () => {
    const body: SavingRequest = { name: 'FD', categoryCode: 'FD', amount: 1000, interestRate: 7.1, savingDate: '2026-12-01', maturityDate: null, remarks: '', tags: '' };
    service.createSaving(body).subscribe();
    const post = http.expectOne(r => r.method === 'POST' && r.url.endsWith('/savings'));
    expect(post.request.body).toEqual(body);
    post.flush(saving('fd', 1000));
    http.expectOne(r => r.method === 'GET' && r.url.endsWith('/savings')).flush([saving('fd', 1000)]);
    http.expectOne(r => r.url.endsWith('/balance/summary')).flush({ totalAssets: 1000, totalLiabilities: 0, netWorth: 1000, equityRatio: 100, assetsByCategory: [] });
    expect(service.total()).toBe(1000);
  });

  it('deletes by id', () => {
    service.deleteSaving('x').subscribe();
    http.expectOne(r => r.method === 'DELETE' && r.url.endsWith('/savings/x')).flush(null);
    http.expectOne(r => r.method === 'GET' && r.url.endsWith('/savings')).flush([]);
    http.expectOne(r => r.url.endsWith('/balance/summary')).flush({});
  });
});
