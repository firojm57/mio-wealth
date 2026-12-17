import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';
import { UserProfile } from '../../models/user.model';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';

const INPUT = 'w-full px-3.5 py-2.5 bg-background border border-border rounded-xl text-text-primary text-xs font-medium focus:outline-none focus:ring-2 focus:ring-accent-primary/20 focus:border-accent-primary';

/** The user's rights over their data: correct details, download everything, delete the account. */
@Component({
  selector: 'app-account',
  standalone: true,
  imports: [FormsModule, ConfirmDialogComponent],
  template: `
    <div class="max-w-2xl space-y-6">
      <h1 class="text-2xl font-extrabold tracking-tight text-text-primary">Account</h1>

      <section class="bg-card border border-border rounded-3xl p-6 space-y-4">
        <h2 class="text-base font-bold text-text-primary">Your details</h2>
        <form (ngSubmit)="save()" class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          @for (field of nameFields; track field.name) {
            <label class="block text-[11px] font-semibold text-text-secondary uppercase tracking-wider">
              {{ field.label }}
              <input type="text" [name]="field.name" [attr.name]="field.name" [attr.autocomplete]="field.autocomplete" [(ngModel)]="details[field.name]" maxlength="100" [class]="inputClass + ' mt-1 normal-case'" />
            </label>
          }
          <label class="block sm:col-span-2 text-[11px] font-semibold text-text-secondary uppercase tracking-wider">
            E-mail *
            <input type="email" name="email" autocomplete="email" [(ngModel)]="details.email" maxlength="150" [class]="inputClass + ' mt-1 normal-case'" />
          </label>
          <label class="block text-[11px] font-semibold text-text-secondary uppercase tracking-wider">
            Mobile
            <input type="tel" name="mobile" autocomplete="tel" [(ngModel)]="details.mobile" maxlength="30" [class]="inputClass + ' mt-1 normal-case'" />
          </label>
          @if (submitted() && problem()) {
            <p class="sm:col-span-3 text-[11px] font-medium text-feedback-danger" role="alert">{{ problem() }}</p>
          }
          <div class="sm:col-span-3">
            <button type="submit" [disabled]="saving()"
              class="px-6 py-2.5 rounded-full bg-text-primary text-card text-xs font-semibold hover:opacity-90 disabled:opacity-50 cursor-pointer">
              Save details
            </button>
          </div>
        </form>
      </section>

      <section class="bg-card border border-border rounded-3xl p-6 space-y-3">
        <h2 class="text-base font-bold text-text-primary">Download your data</h2>
        <p class="text-xs text-text-secondary">One file (JSON) with your details and every investment, saving, debt, cash-flow entry and category.</p>
        <a [href]="exportUrl" download
          class="inline-block px-6 py-2.5 rounded-full border border-border text-xs font-semibold text-text-primary hover:bg-background">
          Download your data
        </a>
      </section>

      <section class="bg-card border border-feedback-danger/40 rounded-3xl p-6 space-y-3">
        <h2 class="text-base font-bold text-text-primary">Delete account</h2>
        <p class="text-xs text-text-secondary">Removes your account and everything in it for good. It cannot be undone, so download your data first if you want a copy.</p>
        <button type="button" (click)="openDelete()"
          class="px-6 py-2.5 rounded-full bg-feedback-danger text-white text-xs font-semibold hover:bg-feedback-danger/90 cursor-pointer">
          Delete account
        </button>
      </section>
    </div>

    <app-confirm-dialog
      [isOpen]="deleteOpen()"
      title="Delete your account?"
      message="This removes your account and all your records at once. It cannot be undone."
      tone="danger"
      confirmText="Delete for good"
      [isSubmitting]="deleting()"
      (confirm)="deleteAccount()"
      (cancel)="deleteOpen.set(false)">
      <label confirm-extra class="block pt-2 text-[11px] font-semibold text-text-secondary">
        Type your password to confirm
        <input type="password" name="deletePassword" aria-describedby="delete-password-error" [(ngModel)]="deletePassword" autocomplete="current-password" [class]="inputClass + ' mt-1'" />
        @if (deleteError()) {
          <span id="delete-password-error" class="block mt-1 font-medium text-feedback-danger">{{ deleteError() }}</span>
        }
      </label>
    </app-confirm-dialog>
  `
})
export class AccountComponent {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);

  protected readonly inputClass = INPUT;
  protected readonly exportUrl = `${environment.apiPrefix}/users/me/export`;
  protected readonly nameFields = [
    { name: 'firstName', label: 'First name *', autocomplete: 'given-name' },
    { name: 'middleName', label: 'Middle name', autocomplete: 'additional-name' },
    { name: 'lastName', label: 'Last name *', autocomplete: 'family-name' }
  ] as const;

  readonly details: Record<'firstName' | 'middleName' | 'lastName' | 'email' | 'mobile', string> = {
    firstName: '', middleName: '', lastName: '', email: '', mobile: ''
  };
  readonly submitted = signal(false);
  readonly saving = signal(false);
  readonly deleteOpen = signal(false);
  readonly deleting = signal(false);
  readonly deleteError = signal('');
  deletePassword = '';

  constructor() {
    const user = this.authService.currentUser();
    for (const key of Object.keys(this.details) as (keyof typeof this.details)[]) {
      this.details[key] = user?.[key] ?? '';
    }
  }

  /** The sign-up form's rules; empty when the details can be saved. */
  problem(): string {
    if (!this.details.firstName.trim() || !this.details.lastName.trim()) return 'First and last name are required';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.details.email.trim())) return 'Please enter a valid email address';
    return '';
  }

  save(): void {
    this.submitted.set(true);
    if (this.problem()) return;
    this.saving.set(true);
    const body = Object.fromEntries(Object.entries(this.details).map(([k, v]) => [k, v.trim() || null]));
    this.http.put<UserProfile>(`${environment.apiPrefix}/users/profile`, body).subscribe({
      next: (profile) => {
        this.saving.set(false);
        this.authService.currentUser.update((user) => ({ ...user, ...profile }));
        this.toastService.showToast('Your details are saved.', 'success');
      },
      error: () => this.saving.set(false)
    });
  }

  openDelete(): void {
    this.deletePassword = '';
    this.deleteError.set('');
    this.deleteOpen.set(true);
  }

  deleteAccount(): void {
    if (!this.deletePassword) {
      this.deleteError.set('Type your password to confirm');
      return;
    }
    this.deleting.set(true);
    this.http.post<void>(`${environment.apiPrefix}/users/me/delete`, { password: this.deletePassword }).subscribe({
      next: () => this.authService.logout('Your account and all its data have been deleted.', 'success'),
      error: (error: HttpErrorResponse) => {
        this.deleting.set(false);
        this.deletePassword = '';
        this.deleteError.set(error.status === 403 ? 'That password is wrong.' : '');
      }
    });
  }
}
