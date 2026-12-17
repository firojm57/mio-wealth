import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { SignupComponent } from './signup.component';

describe('SignupComponent', () => {
  function form(userId: string, password: string, consent = true): SignupComponent {
    TestBed.configureTestingModule({
      imports: [SignupComponent, TranslateModule.forRoot()],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    const component = TestBed.createComponent(SignupComponent).componentInstance;
    Object.assign(component, { firstName: 'Firoj', lastName: 'M', email: 'f@example.com', userId, password, confirmPassword: password, consent });
    return component;
  }

  it('blocks a 7 character password before calling the server', () => {
    const component = form('firoj', '1234567');
    component.onSubmit();
    expect(component.passwordProblem()).toBe('Password must be 8 to 72 characters');
    TestBed.inject(HttpTestingController).expectNone(() => true);
  });

  it('blocks a password equal to the user ID and a short user ID', () => {
    expect(form('Firoj123', 'firoj123').passwordProblem()).toBe('Password must not be the same as your user ID');
    TestBed.resetTestingModule();
    expect(form('abc', 'abc12345').isValidUserId()).toBe(false);
  });

  it('sends a valid sign-up', () => {
    form('firoj', 'abc12345').onSubmit();
    const req = TestBed.inject(HttpTestingController).expectOne(r => r.url.endsWith('/auth/register'));
    expect(req.request.body).toMatchObject({ userId: 'firoj', password: 'abc12345', consent: true });
  });

  it('does not sign up until the terms box is ticked', () => {
    const component = form('firoj', 'abc12345', false);
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectNone(() => true);
  });

  it('links the terms and privacy notice from the form', () => {
    TestBed.configureTestingModule({
      imports: [SignupComponent, TranslateModule.forRoot()],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    const fixture = TestBed.createComponent(SignupComponent);
    fixture.componentInstance.formSubmitted.set(true);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('input[name=consent]').checked).toBe(false);
    const text: string = fixture.nativeElement.textContent;
    expect(text).toContain('You must accept the terms to create an account');
    const hrefs = [...fixture.nativeElement.querySelectorAll('a')].map((a: HTMLAnchorElement) => a.getAttribute('href'));
    expect(hrefs).toEqual(expect.arrayContaining(['/terms', '/privacy']));
  });
});
