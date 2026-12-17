import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { ToastService } from './toast.service';
import { errorInterceptor } from '../interceptors/error.interceptor';

describe('AuthService', () => {
  const toast = { showToast: vi.fn() };
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    toast.showToast.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
        provideRouter([{ path: 'login', children: [] }]),
        { provide: ToastService, useValue: toast }
      ]
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  it('restores who is signed in from the session cookie', () => {
    auth.restoreSession().subscribe();
    http.expectOne('/api/v1/users/profile').flush({ firstName: 'Asha', lastName: 'Rao', email: 'asha@example.com' });
    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.currentUser()?.firstName).toBe('Asha');
  });

  it.each([[204, 'nobody signed in'], [401, 'a session the server refused']])('stays signed out, quietly, on %i (%s)', (status) => {
    let done = false;
    auth.restoreSession().subscribe({ complete: () => (done = true) });
    http.expectOne('/api/v1/users/profile').flush(null, { status, statusText: 'x' });
    expect(done).toBe(true);
    expect(auth.isAuthenticated()).toBe(false);
    expect(toast.showToast).not.toHaveBeenCalled();
    http.expectNone('/api/v1/auth/logout');
  });

  it('keeps nothing about the session in browser storage', () => {
    localStorage.clear();
    sessionStorage.clear();
    auth.login({ userId: 'asha', password: 'x' }).subscribe();
    http.expectOne('/api/v1/auth/login').flush({ userId: 'asha', userProfile: { firstName: 'Asha', lastName: 'Rao', email: 'a@example.com' } });
    expect(auth.currentUser()?.userId).toBe('asha');
    expect(localStorage.length + sessionStorage.length).toBe(0);
  });

  it('signs out on the server, which clears the cookie', () => {
    auth.currentUser.set({ firstName: 'Asha', lastName: 'Rao', email: 'a@example.com' });
    auth.logout();
    expect(http.expectOne('/api/v1/auth/logout').request.method).toBe('POST');
    expect(auth.isAuthenticated()).toBe(false);
  });
});
