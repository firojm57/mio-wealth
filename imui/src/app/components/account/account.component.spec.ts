import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { AccountComponent } from './account.component';
import { AuthService } from '../../services/auth.service';

describe('AccountComponent', () => {
  function render() {
    TestBed.configureTestingModule({
      imports: [AccountComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([{ path: 'login', children: [] }])]
    });
    TestBed.inject(AuthService).currentUser.set({ firstName: 'Asha', lastName: 'Rao', email: 'asha@example.com', userId: 'asha' });
    const fixture = TestBed.createComponent(AccountComponent);
    fixture.detectChanges();
    return { fixture, component: fixture.componentInstance, http: TestBed.inject(HttpTestingController) };
  }

  it('starts from the signed-in details and saves corrections', () => {
    const { component, http } = render();
    expect(component.details.email).toBe('asha@example.com');
    component.details.lastName = 'Iyer ';
    component.save();
    const req = http.expectOne('/api/v1/users/profile');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toMatchObject({ firstName: 'Asha', middleName: null, lastName: 'Iyer', email: 'asha@example.com' });
    req.flush({ firstName: 'Asha', lastName: 'Iyer', email: 'asha@example.com' });
    expect(TestBed.inject(AuthService).currentUser()).toMatchObject({ lastName: 'Iyer', userId: 'asha' });
  });

  it('does not send details that break the sign-up rules', () => {
    const { component, http } = render();
    component.details.email = 'not-an-email';
    component.save();
    expect(component.problem()).toBe('Please enter a valid email address');
    http.expectNone(() => true);
  });

  it('links the download to the export file', () => {
    const { fixture } = render();
    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('a[download]');
    expect(link.getAttribute('href')).toBe('/api/v1/users/me/export');
  });

  it('keeps the account and says so when the password is wrong', () => {
    const { component, http } = render();
    component.openDelete();
    component.deleteAccount();
    expect(component.deleteError()).toBe('Type your password to confirm');
    http.expectNone(() => true);

    component.deletePassword = 'wrong';
    component.deleteAccount();
    http.expectOne('/api/v1/users/me/delete').flush({ message: 'That password is wrong.' }, { status: 403, statusText: 'Forbidden' });
    expect(component.deleteError()).toBe('That password is wrong.');
    expect(component.deleteOpen()).toBe(true);
    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(true);
  });

  it('signs out and goes to sign-in after the account is deleted', () => {
    const { component, http } = render();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate');
    component.openDelete();
    component.deletePassword = 'Str0ng!Passw0rd';
    component.deleteAccount();
    const req = http.expectOne('/api/v1/users/me/delete');
    expect(req.request.body).toEqual({ password: 'Str0ng!Passw0rd' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});
