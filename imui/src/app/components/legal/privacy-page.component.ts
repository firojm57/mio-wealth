import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LegalPageComponent } from './legal-page.component';
import { GRIEVANCE_EMAIL } from './legal';

@Component({
  selector: 'app-privacy-page',
  standalone: true,
  imports: [LegalPageComponent, RouterLink],
  template: `
    <app-legal-page title="Privacy notice">
      <p>Mio Wealth helps you keep track of what you own and owe. This notice explains what personal data we hold, why, and what you can do about it. It follows India's Digital Personal Data Protection Act, 2023.</p>

      <h2>What we collect and why</h2>
      <ul>
        <li><strong>When you sign up:</strong> your name, e-mail address, user ID and, if you add it, your mobile number. We use them to run your account and to send password-reset e-mails you ask for.</li>
        <li><strong>Your password:</strong> we store only a one-way hash of it, never the password itself.</li>
        <li><strong>What you enter:</strong> your investments, savings, debts, cash-flow entries with their tax details, and categories. We use them only to show you your own totals and lists.</li>
        <li><strong>Your agreement:</strong> when you agreed to this notice and the terms, and which version.</li>
        <li><strong>Your IP address:</strong> held briefly in memory to slow down repeated sign-in attempts, and not stored.</li>
        <li><strong>Server logs:</strong> technical records of requests and errors, kept for 30 days to keep the service working and safe.</li>
      </ul>

      <h2>Where it is kept and who sees it</h2>
      <p>Your data is stored on servers in India. We do not sell it, share it for marketing or use it for advertising. The only outside service that receives any of it is our e-mail provider, which gets your e-mail address and a reset link when you ask to reset your password.</p>

      <h2>How long we keep it</h2>
      <p>We keep your data while you have an account. When you delete your account, your records and sign-in details are removed at once, and they leave our backups within 14 days.</p>

      <h2>Cookies</h2>
      <p>We use only two cookies, both strictly necessary: one keeps you signed in, and one protects your forms from being sent by other sites. There are no tracking or advertising cookies, so there is nothing to choose.</p>

      <h2>Your rights</h2>
      <ul>
        <li><strong>See your data:</strong> everything you entered is shown in the app, and Download your data on the Account page gives you all of it in one file.</li>
        <li><strong>Correct it:</strong> edit any record in the app, and your name, e-mail and mobile on the Account page.</li>
        <li><strong>Erase it and withdraw consent:</strong> Delete account on the Account page removes your data and ends your consent.</li>
        <li><strong>Nominate someone:</strong> you can name a person to use these rights for you if you die or cannot act; write to the contact below.</li>
      </ul>

      <h2>Questions and complaints</h2>
      @if (grievanceEmail) {
        <p>Write to our grievance officer at <a class="font-semibold text-accent-secondary hover:underline" [href]="'mailto:' + grievanceEmail">{{ grievanceEmail }}</a>. We will answer within 30 days.</p>
      } @else {
        <p>Our grievance officer's contact will be published here before launch.</p>
      }
      <p>If you are not satisfied with our answer, you can complain to the Data Protection Board of India.</p>

      <p>See also our <a routerLink="/terms" class="font-semibold text-accent-secondary hover:underline">terms of use</a>.</p>
    </app-legal-page>
  `
})
export class PrivacyPageComponent {
  protected readonly grievanceEmail = GRIEVANCE_EMAIL;
}
