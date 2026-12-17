import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Sign in · Mio Wealth',
    loadComponent: () => import('./components/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'signup',
    title: 'Create account · Mio Wealth',
    loadComponent: () => import('./components/signup/signup.component').then(m => m.SignupComponent)
  },
  {
    path: 'forgot-password',
    title: 'Forgot password · Mio Wealth',
    loadComponent: () => import('./components/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
  },
  {
    path: 'reset-password',
    title: 'Reset password · Mio Wealth',
    loadComponent: () => import('./components/reset-password/reset-password.component').then(m => m.ResetPasswordComponent)
  },
  {
    path: 'privacy',
    title: 'Privacy notice · Mio Wealth',
    loadComponent: () => import('./components/legal/privacy-page.component').then(m => m.PrivacyPageComponent)
  },
  {
    path: 'terms',
    title: 'Terms of use · Mio Wealth',
    loadComponent: () => import('./components/legal/terms-page.component').then(m => m.TermsPageComponent)
  },
  {
    path: 'overview',
    title: 'Overview · Mio Wealth',
    loadComponent: () => import('./components/dashboard-viewport/dashboard-viewport.component').then(m => m.DashboardViewportComponent),
    canActivate: [authGuard]
  },
  {
    path: 'investments',
    title: 'Investments · Mio Wealth',
    loadComponent: () => import('./components/investment/investment.component').then(m => m.InvestmentComponent),
    canActivate: [authGuard]
  },
  {
    path: 'savings',
    title: 'Savings · Mio Wealth',
    loadComponent: () => import('./components/savings/savings.component').then(m => m.SavingsComponent),
    canActivate: [authGuard]
  },
  {
    path: 'balance',
    title: 'Balance · Mio Wealth',
    loadComponent: () => import('./components/balance/balance.component').then(m => m.BalanceComponent),
    canActivate: [authGuard]
  },
  {
    path: 'cash-flow',
    title: 'Cash flow · Mio Wealth',
    loadComponent: () => import('./components/cash-flow/cash-flow.component').then(m => m.CashFlowComponent),
    canActivate: [authGuard]
  },
  {
    path: 'debt',
    title: 'Debt · Mio Wealth',
    loadComponent: () => import('./components/debt/debt.component').then(m => m.DebtComponent),
    canActivate: [authGuard]
  },
  {
    path: 'account',
    title: 'Account · Mio Wealth',
    loadComponent: () => import('./components/account/account.component').then(m => m.AccountComponent),
    canActivate: [authGuard]
  },
  {
    path: '',
    redirectTo: 'overview',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'overview'
  }
];
