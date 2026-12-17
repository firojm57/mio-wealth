import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LEGAL_VERSION } from './legal';

/** Shared frame of the privacy notice and terms: title, version date, the text, and a way back. */
@Component({
  selector: 'app-legal-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <article class="max-w-2xl mx-auto p-4 sm:p-8 text-sm leading-relaxed text-text-primary [&_h2]:text-base [&_h2]:font-bold [&_h2]:mt-6 [&_h2]:mb-2 [&_p]:mb-3 [&_ul]:list-disc [&_ul]:pl-5 [&_ul]:mb-3 [&_li]:mb-1">
      <h1 class="text-2xl font-extrabold tracking-tight">{{ title() }}</h1>
      <p class="text-xs text-text-secondary">Version {{ version }}</p>
      <ng-content />
      <a [routerLink]="authService.isAuthenticated() ? '/overview' : '/login'"
        class="inline-block mt-6 font-semibold text-accent-secondary hover:underline">
        {{ authService.isAuthenticated() ? 'Back to overview' : 'Back to sign in' }}
      </a>
    </article>
  `
})
export class LegalPageComponent {
  protected readonly authService = inject(AuthService);
  readonly title = input.required<string>();
  protected readonly version = LEGAL_VERSION;
}
