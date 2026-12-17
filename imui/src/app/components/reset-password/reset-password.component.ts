import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="min-h-screen flex items-center justify-center p-4 bg-background text-text-primary">
      <div class="w-full max-w-md bg-card border border-border rounded-3xl p-8 shadow-xl animate-fade-in">
        <h1 class="text-xl font-extrabold tracking-tight text-text-primary mb-6">Choose a new password</h1>
        @if (linkFailed()) {
          <p class="text-sm text-feedback-danger">This link is invalid or has expired.</p>
        } @else {
          <form (ngSubmit)="onSubmit()" class="space-y-4">
            <div>
              <label for="reset-password-password" class="block text-xs font-semibold text-text-secondary mb-1.5 uppercase tracking-wider">New password</label>
              <input aria-describedby="reset-password-password-error" id="reset-password-password" autocomplete="new-password" type="password" name="password" [(ngModel)]="password" maxlength="72" placeholder="••••••••"
                class="w-full px-4 py-3 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-sm font-medium"
                [ngClass]="formSubmitted() && passwordProblem() ? 'border-feedback-danger' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'" />
              @if (formSubmitted() && passwordProblem()) {
                <p id="reset-password-password-error" class="text-[11px] font-medium text-feedback-danger mt-1">{{ passwordProblem() }}</p>
              }
            </div>
            <div>
              <label for="reset-password-confirm-password" class="block text-xs font-semibold text-text-secondary mb-1.5 uppercase tracking-wider">Confirm new password</label>
              <input aria-describedby="reset-password-confirm-password-error" id="reset-password-confirm-password" autocomplete="new-password" type="password" name="confirmPassword" [(ngModel)]="confirmPassword" maxlength="72" placeholder="••••••••"
                class="w-full px-4 py-3 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-sm font-medium"
                [ngClass]="formSubmitted() && confirmPassword !== password ? 'border-feedback-danger' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'" />
              @if (formSubmitted() && confirmPassword !== password) {
                <p id="reset-password-confirm-password-error" class="text-[11px] font-medium text-feedback-danger mt-1">Passwords don't match</p>
              }
            </div>
            <button type="submit" [disabled]="isLoading()"
              class="w-full py-3 px-4 bg-text-primary text-card font-semibold text-sm rounded-xl hover:opacity-90 transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed shadow-md">
              {{ isLoading() ? 'Saving...' : 'Set new password' }}
            </button>
          </form>
        }
        <div class="mt-8 pt-5 border-t border-border/60 text-center">
          <a routerLink="/forgot-password" class="text-xs font-semibold text-accent-secondary hover:underline">Request a new link</a>
        </div>
      </div>
    </div>
  `
})
export class ResetPasswordComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toastService = inject(ToastService);
  private readonly token = inject(ActivatedRoute).snapshot.queryParamMap.get('token') ?? '';

  password = '';
  confirmPassword = '';
  readonly isLoading = signal(false);
  readonly formSubmitted = signal(false);
  readonly linkFailed = signal(!this.token);

  passwordProblem(): string {
    return this.password.length < 8 || this.password.length > 72 ? 'Password must be 8 to 72 characters' : '';
  }

  onSubmit(): void {
    this.formSubmitted.set(true);
    if (this.passwordProblem() || this.confirmPassword !== this.password) return;
    this.isLoading.set(true);
    this.authService.resetPassword(this.token, this.password).subscribe({
      next: () => {
        this.toastService.showToast('Password changed. Please sign in with your new password.', 'success');
        this.router.navigate(['/login']);
      },
      error: (error) => {
        this.isLoading.set(false);
        this.linkFailed.set(error.error?.message === 'This link is invalid or has expired.');
      }
    });
  }
}
