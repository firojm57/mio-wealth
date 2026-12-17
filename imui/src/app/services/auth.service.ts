import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, catchError, of, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, LoginRequest, UserProfile, UserRegisterRequest } from '../models/user.model';
import { ToastService, ToastType } from './toast.service';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly toastService = inject(ToastService);

  /** The session itself is an HttpOnly cookie the page cannot read; only who is signed in is kept, in memory. */
  readonly currentUser = signal<UserProfile | null>(null);

  readonly isAuthenticated = computed(() => !!this.currentUser());

  /** On start (and reload) the session cookie, if any, says who is signed in; 204 means nobody is. */
  restoreSession(): Observable<unknown> {
    return this.http.get<UserProfile>(`${environment.apiPrefix}/users/profile`).pipe(
      tap((profile) => this.currentUser.set(profile)),
      catchError(() => of(null))
    );
  }

  login(credentials: LoginRequest): Observable<AuthResponse> {
    const url = `${environment.apiPrefix}/auth/login`;
    return this.http.post<AuthResponse>(url, credentials).pipe(
      tap((response) => {
        this.currentUser.set({ ...response.userProfile, userId: response.userId });
        this.toastService.showToast('Successfully signed in.', 'success');
      })
    );
  }

  register(data: UserRegisterRequest): Observable<any> {
    const url = `${environment.apiPrefix}/auth/register`;
    return this.http.post(url, data).pipe(
      tap(() => {
        this.toastService.showToast('Account registered successfully. You can now sign in.', 'success');
      })
    );
  }

  forgotPassword(email: string): Observable<void> {
    return this.http.post<void>(`${environment.apiPrefix}/auth/forgot-password`, { email });
  }

  resetPassword(token: string, password: string): Observable<void> {
    return this.http.post<void>(`${environment.apiPrefix}/auth/reset-password`, { token, password });
  }

  logout(message: string = 'You have been signed out.', toastType: ToastType = 'info'): void {
    this.http.post<void>(`${environment.apiPrefix}/auth/logout`, null).subscribe({ error: () => {} });
    this.currentUser.set(null);
    this.toastService.showToast(message, toastType);
    this.router.navigate(['/login']);
  }
}
