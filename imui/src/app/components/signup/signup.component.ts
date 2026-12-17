import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, TranslateModule],
  template: `
    <div class="min-h-screen flex items-center justify-center p-4 bg-background text-text-primary transition-colors duration-300">
      <div class="w-full max-w-md bg-card border border-border rounded-3xl p-8 shadow-xl backdrop-blur-md animate-fade-in my-8">
        <!-- Logo & Header -->
        <div class="text-center mb-6">
          <div class="w-14 h-14 bg-accent-secondary rounded-2xl flex items-center justify-center text-white mx-auto shadow-md shadow-accent-secondary/30 mb-4">
            <svg class="w-8 h-8"><use href="assets/icons.svg#icon-logo"></use></svg>
          </div>
          <h1 class="text-2xl font-extrabold tracking-tight text-text-primary">
            Create an <span class="font-semibold text-accent-secondary">Account</span>
          </h1>
          <p class="text-xs text-text-secondary mt-1 font-medium">
            Start managing your wealth, assets, and investments.
          </p>
        </div>

        <!-- Registration Form -->
        <form (ngSubmit)="onSubmit()" class="space-y-3.5">
          <!-- Name Row -->
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label for="signup-first-name" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
                First Name *
              </label>
              <input aria-describedby="signup-first-name-error" id="signup-first-name" autocomplete="given-name"
                type="text"
                name="firstName"
                [(ngModel)]="firstName"
                placeholder="e.g. Alex"
                class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
                [ngClass]="formSubmitted() && !firstName.trim() ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
              />
              @if (formSubmitted() && !firstName.trim()) {
                <p id="signup-first-name-error" class="text-[11px] font-medium text-feedback-danger mt-1">First name is required</p>
              }
            </div>
            <div>
              <label for="signup-last-name" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
                Last Name *
              </label>
              <input aria-describedby="signup-last-name-error" id="signup-last-name" autocomplete="family-name"
                type="text"
                name="lastName"
                [(ngModel)]="lastName"
                placeholder="e.g. Smith"
                class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
                [ngClass]="formSubmitted() && !lastName.trim() ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
              />
              @if (formSubmitted() && !lastName.trim()) {
                <p id="signup-last-name-error" class="text-[11px] font-medium text-feedback-danger mt-1">Last name is required</p>
              }
            </div>
          </div>

          <!-- Email -->
          <div>
            <label for="signup-email" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
              Email Address *
            </label>
            <input aria-describedby="signup-email-error" id="signup-email" autocomplete="email"
              type="email"
              name="email"
              [(ngModel)]="email"
              placeholder="e.g. user@example.com"
              class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
              [ngClass]="formSubmitted() && (!email.trim() || !isValidEmail(email)) ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
            />
            @if (formSubmitted() && !email.trim()) {
              <p id="signup-email-error" class="text-[11px] font-medium text-feedback-danger mt-1">Email is required</p>
            } @else if (formSubmitted() && !isValidEmail(email)) {
              <p id="signup-email-error" class="text-[11px] font-medium text-feedback-danger mt-1">Please enter a valid email address</p>
            }
          </div>

          <!-- User ID -->
          <div>
            <label for="signup-user-id" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
              User ID / Username *
            </label>
            <input aria-describedby="signup-user-id-error" id="signup-user-id" autocomplete="username"
              type="text"
              name="userId"
              [(ngModel)]="userId"
              placeholder="e.g. alex_smith"
              maxlength="30"
              class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
              [ngClass]="formSubmitted() && !isValidUserId() ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
            />
            @if (formSubmitted() && !isValidUserId()) {
              <p id="signup-user-id-error" class="text-[11px] font-medium text-feedback-danger mt-1">Use 4 to 30 letters, digits, dots, underscores or hyphens</p>
            }
          </div>

          <!-- Password -->
          <div>
            <label for="signup-password" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
              Password *
            </label>
            <input aria-describedby="signup-password-error" id="signup-password" autocomplete="new-password"
              type="password"
              name="password"
              [(ngModel)]="password"
              placeholder="8 to 72 characters"
              maxlength="72"
              class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
              [ngClass]="formSubmitted() && passwordProblem() ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
            />
            @if (formSubmitted() && passwordProblem()) {
              <p id="signup-password-error" class="text-[11px] font-medium text-feedback-danger mt-1">{{ passwordProblem() }}</p>
            }
          </div>

          <!-- Confirm Password -->
          <div>
            <label for="signup-confirm-password" class="block text-[11px] font-semibold text-text-secondary mb-1 uppercase tracking-wider">
              Confirm Password *
            </label>
            <input aria-describedby="signup-confirm-password-error" id="signup-confirm-password" autocomplete="new-password"
              type="password"
              name="confirmPassword"
              [(ngModel)]="confirmPassword"
              placeholder="Repeat your password"
              class="w-full px-3.5 py-2.5 bg-background border rounded-xl text-text-primary placeholder:text-text-secondary/50 focus:outline-none transition-all text-xs font-medium"
              [ngClass]="formSubmitted() && (confirmPassword !== password || !confirmPassword) ? 'border-feedback-danger focus:ring-2 focus:ring-feedback-danger/20' : 'border-border focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary'"
            />
            @if (formSubmitted() && !confirmPassword) {
              <p id="signup-confirm-password-error" class="text-[11px] font-medium text-feedback-danger mt-1">Please confirm your password</p>
            } @else if (formSubmitted() && confirmPassword !== password) {
              <p id="signup-confirm-password-error" class="text-[11px] font-medium text-feedback-danger mt-1">Passwords do not match</p>
            }
          </div>

          <!-- Consent -->
          <div>
            <label class="flex items-start gap-2 text-xs text-text-secondary">
              <input type="checkbox" name="consent" aria-describedby="signup-consent-error" [(ngModel)]="consent" class="mt-0.5 accent-accent-secondary" />
              <span>
                I agree to the <a routerLink="/terms" class="font-semibold text-accent-secondary hover:underline">terms of use</a>
                and have read the <a routerLink="/privacy" class="font-semibold text-accent-secondary hover:underline">privacy notice</a>.
              </span>
            </label>
            @if (formSubmitted() && !consent) {
              <p id="signup-consent-error" class="text-[11px] font-medium text-feedback-danger mt-1">You must accept the terms to create an account</p>
            }
          </div>

          <!-- Submit Button -->
          <button
            type="submit"
            [disabled]="isLoading()"
            class="w-full mt-4 py-3 px-4 bg-text-primary text-card font-semibold text-sm rounded-xl hover:opacity-90 active:scale-98 transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed shadow-md"
          >
            @if (isLoading()) {
              <span>Creating Account...</span>
            } @else {
              <span>Create Account</span>
            }
          </button>
        </form>

        <!-- Redirect to Login -->
        <div class="mt-6 pt-5 border-t border-border/60 text-center">
          <p class="text-xs text-text-secondary">
            Already have an account?
            <a
              routerLink="/login"
              class="font-semibold text-accent-secondary hover:underline cursor-pointer ml-1"
            >
              Sign In
            </a>
          </p>
          <p class="text-[11px] text-text-secondary mt-3">
            <a routerLink="/privacy" class="hover:underline">Privacy notice</a>
            <span class="mx-1.5" aria-hidden="true">·</span>
            <a routerLink="/terms" class="hover:underline">Terms of use</a>
          </p>
        </div>
      </div>
    </div>
  `
})
export class SignupComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  firstName = '';
  lastName = '';
  email = '';
  userId = '';
  password = '';
  confirmPassword = '';
  consent = false;

  readonly isLoading = signal<boolean>(false);
  readonly formSubmitted = signal<boolean>(false);

  isValidEmail(email: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
  }

  /** Same rule as the server: 4 to 30 letters, digits, dots, underscores or hyphens. */
  isValidUserId(): boolean {
    return /^[A-Za-z0-9._-]{4,30}$/.test(this.userId.trim());
  }

  /** The server's password rule, worded for the form; empty when the password is fine. */
  passwordProblem(): string {
    if (this.password.length < 8 || this.password.length > 72) return 'Password must be 8 to 72 characters';
    if (this.password.toLowerCase() === this.userId.trim().toLowerCase()) return 'Password must not be the same as your user ID';
    return '';
  }

  isFormValid(): boolean {
    return (
      !!this.firstName.trim() &&
      !!this.lastName.trim() &&
      this.isValidEmail(this.email) &&
      this.isValidUserId() &&
      !this.passwordProblem() &&
      this.password === this.confirmPassword &&
      this.consent
    );
  }

  onSubmit(): void {
    this.formSubmitted.set(true);

    if (!this.isFormValid()) {
      return;
    }

    this.isLoading.set(true);

    this.authService
      .register({
        userId: this.userId.trim(),
        password: this.password,
        firstName: this.firstName.trim(),
        lastName: this.lastName.trim(),
        email: this.email.trim(),
        consent: true
      })
      .subscribe({
        next: () => {
          this.isLoading.set(false);
          this.router.navigate(['/login']);
        },
        error: () => this.isLoading.set(false)
      });
  }
}
