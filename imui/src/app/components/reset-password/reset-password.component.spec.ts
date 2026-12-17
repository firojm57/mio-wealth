import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { ResetPasswordComponent } from './reset-password.component';

describe('ResetPasswordComponent', () => {
  function create(token: string | null): ResetPasswordComponent {
    TestBed.configureTestingModule({
      imports: [ResetPasswordComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap(token ? { token } : {}) } } }
      ]
    });
    return TestBed.createComponent(ResetPasswordComponent).componentInstance;
  }

  it('says the link is invalid when it has no token', () => {
    expect(create(null).linkFailed()).toBe(true);
  });

  it('blocks a short or unconfirmed password before calling the server', () => {
    const component = create('abc');
    Object.assign(component, { password: '1234567', confirmPassword: '1234567' });
    component.onSubmit();
    expect(component.passwordProblem()).toBe('Password must be 8 to 72 characters');
    Object.assign(component, { password: 'N3w!Password', confirmPassword: 'other' });
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectNone(() => true);
  });

  it('sends the token and goes to sign in on success', () => {
    const component = create('abc');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    Object.assign(component, { password: 'N3w!Password', confirmPassword: 'N3w!Password' });
    component.onSubmit();
    const req = TestBed.inject(HttpTestingController).expectOne(r => r.url.endsWith('/auth/reset-password'));
    expect(req.request.body).toEqual({ token: 'abc', password: 'N3w!Password' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('shows the invalid-link message when the server refuses the token', () => {
    const component = create('used');
    Object.assign(component, { password: 'N3w!Password', confirmPassword: 'N3w!Password' });
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectOne(() => true)
      .flush({ message: 'This link is invalid or has expired.' }, { status: 400, statusText: 'Bad Request' });
    expect(component.linkFailed()).toBe(true);
  });
});
