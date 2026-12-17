import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { errorInterceptor } from './error.interceptor';
import { ToastService } from '../services/toast.service';
import { AuthService } from '../services/auth.service';

describe('errorInterceptor', () => {
  const toast = { showToast: vi.fn() };

  const auth = { logout: vi.fn(), isAuthenticated: vi.fn(() => true) };

  function fail(status: number, body: object | null = null, url = '/api/v1/investments'): void {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
        { provide: ToastService, useValue: toast },
        { provide: AuthService, useValue: auth }
      ]
    });
    TestBed.inject(HttpClient).get(url).subscribe({ error: () => {} });
    const req = TestBed.inject(HttpTestingController).expectOne(url);
    if (status === 0) req.error(new ProgressEvent('error'), { status: 0 });
    else req.flush(body, { status, statusText: 'x' });
  }

  beforeEach(() => {
    toast.showToast.mockClear();
    auth.logout.mockClear();
    auth.isAuthenticated.mockReturnValue(true);
  });

  it('shows the server message when there is one', () => {
    fail(400, { message: 'amount: must be more than 0' });
    expect(toast.showToast).toHaveBeenCalledWith('amount: must be more than 0', 'danger');
  });

  it('falls back to a plain message for an unknown 5xx', () => {
    fail(503);
    expect(toast.showToast).toHaveBeenCalledWith('Something went wrong. Please try again.', 'danger');
  });

  it('adds the request ID as a reference to a 500', () => {
    fail(500, { message: 'Something went wrong. Please try again.', requestId: 'abc-123-def' });
    expect(toast.showToast).toHaveBeenCalledWith('Something went wrong. Please try again. Reference: abc-123-def', 'danger');
  });

  it('never talks about offline mode', () => {
    fail(0);
    expect(toast.showToast.mock.calls[0][0]).not.toContain('offline');
  });

  it('signs out when a session ends', () => {
    fail(401);
    expect(auth.logout).toHaveBeenCalledWith('Your session has ended. Please sign in again.', 'danger');
  });

  it('says nothing on a 401 while already signed out', () => {
    auth.isAuthenticated.mockReturnValue(false);
    fail(401, null, '/api/v1/users/profile');
    expect(auth.logout).not.toHaveBeenCalled();
    expect(toast.showToast).not.toHaveBeenCalled();
  });
});
