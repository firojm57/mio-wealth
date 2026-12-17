import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { SignupComponent } from './signup.component';

describe('SignupComponent', () => {
  function form(userId: string, password: string): SignupComponent {
    TestBed.configureTestingModule({
      imports: [SignupComponent, TranslateModule.forRoot()],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    const component = TestBed.createComponent(SignupComponent).componentInstance;
    Object.assign(component, { firstName: 'Firoj', lastName: 'M', email: 'f@example.com', userId, password, confirmPassword: password });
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
    expect(req.request.body).toMatchObject({ userId: 'firoj', password: 'abc12345' });
  });
});
