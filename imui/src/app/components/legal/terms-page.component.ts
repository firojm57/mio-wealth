import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LegalPageComponent } from './legal-page.component';

@Component({
  selector: 'app-terms-page',
  standalone: true,
  imports: [LegalPageComponent, RouterLink],
  template: `
    <app-legal-page title="Terms of use">
      <p>By creating an account you agree to these terms. Please also read our <a routerLink="/privacy" class="font-semibold text-accent-secondary hover:underline">privacy notice</a>.</p>

      <h2>The service</h2>
      <p>Mio Wealth is a free tool for people in India to record and track their own investments, savings, debts and cash flow. It shows totals worked out from what you enter.</p>

      <h2>No investment advice</h2>
      <p>Mio Wealth does not recommend, buy or sell investments and does not give financial, tax or legal advice. It is not registered with SEBI as an investment adviser or research analyst. Decisions about your money are yours; speak to a registered adviser if you need advice.</p>

      <h2>Your account</h2>
      <ul>
        <li>Keep your password to yourself; you are responsible for what is done with your account.</li>
        <li>Enter only your own information, and do not use the service to break the law or to harm it or other users.</li>
        <li>You can delete your account at any time.</li>
      </ul>

      <h2>Accuracy and availability</h2>
      <p>Figures are only as accurate as what you enter, and values you type are not live market prices. We work to keep the service running and your data safe, but we cannot promise it will always be available or free of errors, and we are not liable for losses from relying on it.</p>

      <h2>Changes</h2>
      <p>If we change these terms or the privacy notice, the version date above changes and we will tell you in the app.</p>

      <h2>Law</h2>
      <p>These terms are governed by the laws of India.</p>
    </app-legal-page>
  `
})
export class TermsPageComponent {}
