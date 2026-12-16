import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';
import { LoginComponent } from './components/login/login.component';
import { SignupComponent } from './components/signup/signup.component';
import { ForgotPasswordComponent } from './components/forgot-password/forgot-password.component';
import { ResetPasswordComponent } from './components/reset-password/reset-password.component';
import { DashboardViewportComponent } from './components/dashboard-viewport/dashboard-viewport.component';
import { InvestmentComponent } from './components/investment/investment.component';
import { BalanceComponent } from './components/balance/balance.component';
import { CashFlowComponent } from './components/cash-flow/cash-flow.component';
import { DebtComponent } from './components/debt/debt.component';
import { SavingsComponent } from './components/savings/savings.component';

export const routes: Routes = [
  {
    path: 'login',
    component: LoginComponent
  },
  {
    path: 'signup',
    component: SignupComponent
  },
  {
    path: 'forgot-password',
    component: ForgotPasswordComponent
  },
  {
    path: 'reset-password',
    component: ResetPasswordComponent
  },
  {
    path: 'overview',
    component: DashboardViewportComponent,
    canActivate: [authGuard]
  },
  {
    path: 'investments',
    component: InvestmentComponent,
    canActivate: [authGuard]
  },
  {
    path: 'savings',
    component: SavingsComponent,
    canActivate: [authGuard]
  },
  {
    path: 'balance',
    component: BalanceComponent,
    canActivate: [authGuard]
  },
  {
    path: 'cash-flow',
    component: CashFlowComponent,
    canActivate: [authGuard]
  },
  {
    path: 'debt',
    component: DebtComponent,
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
