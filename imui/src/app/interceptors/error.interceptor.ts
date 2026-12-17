import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ToastService } from '../services/toast.service';
import { AuthService } from '../services/auth.service';

const STATUS_MESSAGES: Record<number, string> = {
  0: "Can't reach Mio Wealth right now. Check your internet connection and try again.",
  403: "You don't have access to this.",
  404: "We couldn't find that. It may have been deleted.",
  500: 'Something went wrong. Please try again.'
};

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const toastService = inject(ToastService);
  const authService = inject(AuthService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      let errorMessage = error.error?.message;

      if (error.status === 401) {
        if (req.url.includes('/auth/login')) {
          errorMessage = errorMessage || 'Wrong user ID or password.';
          toastService.showToast(errorMessage, 'danger');
        } else if (authService.isAuthenticated()) {
          // Signed out already (e.g. the start-up session check): nothing ended, so say nothing.
          errorMessage = errorMessage || 'Your session has ended. Please sign in again.';
          authService.logout(errorMessage, 'danger');
        }
      } else {
        if (!errorMessage) {
          errorMessage = STATUS_MESSAGES[error.status] ?? STATUS_MESSAGES[500];
        }
        if (error.status >= 500 && error.error?.requestId) {
          errorMessage += ` Reference: ${error.error.requestId}`;
        }
        toastService.showToast(errorMessage, 'danger');
      }

      return throwError(() => error);
    })
  );
};
