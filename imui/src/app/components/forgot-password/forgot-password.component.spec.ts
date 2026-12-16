import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ForgotPasswordComponent } from './forgot-password.component';

describe('ForgotPasswordComponent', () => {
  function create(): ForgotPasswordComponent {
    TestBed.configureTestingModule({
      imports: [ForgotPasswordComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    return TestBed.createComponent(ForgotPasswordComponent).componentInstance;
  }

  it('does not call the server for an invalid e-mail', () => {
    const component = create();
    component.email = 'not-an-email';
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectNone(() => true);
    expect(component.sent()).toBe(false);
  });

  it('shows the same confirmation once the server accepts', () => {
    const component = create();
    component.email = ' f@example.com ';
    component.onSubmit();
    const req = TestBed.inject(HttpTestingController).expectOne(r => r.url.endsWith('/auth/forgot-password'));
    expect(req.request.body).toEqual({ email: 'f@example.com' });
    req.flush(null, { status: 202, statusText: 'Accepted' });
    expect(component.sent()).toBe(true);
  });

  it('lets the user try again after an error', () => {
    const component = create();
    component.email = 'f@example.com';
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectOne(() => true)
      .flush({ message: 'Too many attempts.' }, { status: 429, statusText: 'Too Many Requests' });
    expect(component.sent()).toBe(false);
    expect(component.isLoading()).toBe(false);
  });
});
