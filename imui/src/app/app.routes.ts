import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./components/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'signup',
    loadComponent: () => import('./components/signup/signup.component').then(m => m.SignupComponent)
  },
  {
    path: 'forgot-password',
    loadComponent: () => import('./components/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
  },
  {
    path: 'reset-password',
    loadComponent: () => import('./components/reset-password/reset-password.component').then(m => m.ResetPasswordComponent)
  },
  {
    path: 'privacy',
    loadComponent: () => import('./components/legal/privacy-page.component').then(m => m.PrivacyPageComponent)
  },
  {
    path: 'terms',
    loadComponent: () => import('./components/legal/terms-page.component').then(m => m.TermsPageComponent)
  },
  {
    path: 'overview',
    loadComponent: () => import('./components/dashboard-viewport/dashboard-viewport.component').then(m => m.DashboardViewportComponent),
    canActivate: [authGuard]
  },
  {
    path: 'investments',
    loadComponent: () => import('./components/investment/investment.component').then(m => m.InvestmentComponent),
    canActivate: [authGuard]
  },
  {
    path: 'savings',
    loadComponent: () => import('./components/savings/savings.component').then(m => m.SavingsComponent),
    canActivate: [authGuard]
  },
  {
    path: 'balance',
    loadComponent: () => import('./components/balance/balance.component').then(m => m.BalanceComponent),
    canActivate: [authGuard]
  },
  {
    path: 'cash-flow',
    loadComponent: () => import('./components/cash-flow/cash-flow.component').then(m => m.CashFlowComponent),
    canActivate: [authGuard]
  },
  {
    path: 'debt',
    loadComponent: () => import('./components/debt/debt.component').then(m => m.DebtComponent),
    canActivate: [authGuard]
  },
  {
    path: 'account',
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
