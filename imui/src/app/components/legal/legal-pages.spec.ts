import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Type } from '@angular/core';
import { PrivacyPageComponent } from './privacy-page.component';
import { TermsPageComponent } from './terms-page.component';
import { LEGAL_VERSION } from './legal';
import { AuthService } from '../../services/auth.service';

describe('Legal pages', () => {
  function render(page: Type<unknown>, signedIn = false): HTMLElement {
    TestBed.configureTestingModule({
      imports: [page],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    if (signedIn) TestBed.inject(AuthService).currentUser.set({ userId: 'firoj' } as never);
    const fixture = TestBed.createComponent(page);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  it.each([PrivacyPageComponent, TermsPageComponent])('%o shows the version date and a way back to sign in', (page) => {
    const el = render(page);
    expect(el.textContent).toContain(`Version ${LEGAL_VERSION}`);
    expect(el.querySelector('a[href="/login"]')?.textContent).toContain('Back to sign in');
  });

  it('sends a signed-in reader back to the overview', () => {
    expect(render(TermsPageComponent, true).querySelector('a[href="/overview"]')).not.toBeNull();
  });

  it('covers what is collected, rights, cookies and the Data Protection Board', () => {
    const text = render(PrivacyPageComponent).textContent!;
    for (const point of ['name, e-mail address, user ID', 'one-way hash', 'servers in India', 'do not sell', '14 days', 'strictly necessary',
      'Correct it', 'Erase it and withdraw consent', 'Nominate someone', 'Data Protection Board of India']) {
      expect(text).toContain(point);
    }
  });

  it('says the service is free, gives no advice and is not SEBI-registered', () => {
    const text = render(TermsPageComponent).textContent!;
    expect(text).toContain('free');
    expect(text).toContain('does not recommend');
    expect(text).toContain('not registered with SEBI');
  });
});
