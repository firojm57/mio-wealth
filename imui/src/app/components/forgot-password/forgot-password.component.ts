import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="min-h-screen flex items-center justify-center p-4 bg-background text-text-primary">
      <div class="w-full max-w-md bg-card border border-border rounded-3xl p-8 shadow-xl animate-fade-in">
        <h1 class="text-xl font-extrabold tracking-tight text-text-primary mb-2">Forgot your password?</h1>
        @if (sent()) {
          <p class="text-sm text-text-secondary">
            If an account uses this e-mail, we've sent a reset link. It works once, for 30 minutes.
          </p>
        } @else {
          <p class="text-sm text-text-secondary mb-6">Enter the e-mail you signed up with and we'll send you a link to choose a new password.</p>
          <form (ngSubmit)="onSubmit()" class="space-y-4">
            <div>
              <label for="forgot-password-email" class="block text-xs font-semibold text-text-secondary mb-1.5 uppercase tracking-wider">E-mail</label>
              <input aria-describedby="forgot-password-email-error" id="forgot-password-email" autocomplete="email" type="email" name="email" [(ngModel)]="email" maxlength="150" placeholder="you@example.com"
                class="w-full px-4 py-3 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-sm font-medium"
                [ngClass]="formSubmitted() && !isValidEmail() ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'" />
              @if (formSubmitted() && !isValidEmail()) {
                <p id="forgot-password-email-error" class="text-[11px] font-medium text-feedback-danger mt-1">Enter a valid e-mail address</p>
              }
            </div>
            <button type="submit" [disabled]="isLoading()"
              class="w-full py-3 px-4 bg-text-primary text-card font-semibold text-sm rounded-xl hover:opacity-90 transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed shadow-md">
              {{ isLoading() ? 'Sending...' : 'Send reset link' }}
            </button>
          </form>
        }
        <div class="mt-8 pt-5 border-t border-border/60 text-center">
          <a routerLink="/login" class="text-xs font-semibold text-accent-secondary hover:underline">Back to sign in</a>
        </div>
      </div>
    </div>
  `
})
export class ForgotPasswordComponent {
  private readonly authService = inject(AuthService);

  email = '';
  readonly isLoading = signal(false);
  readonly formSubmitted = signal(false);
  readonly sent = signal(false);

  isValidEmail(): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.email.trim());
  }

  onSubmit(): void {
    this.formSubmitted.set(true);
    if (!this.isValidEmail()) return;
    this.isLoading.set(true);
    this.authService.forgotPassword(this.email.trim()).subscribe({
      next: () => this.sent.set(true),
      error: () => this.isLoading.set(false)
    });
  }
}
