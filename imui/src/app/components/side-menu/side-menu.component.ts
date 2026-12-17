import { Component, inject } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { DashboardService } from '../../services/dashboard.service';

export interface NavItem {
  route: string;
  icon: string;
  translationKey: string;
}

@Component({
  selector: 'app-side-menu',
  standalone: true,
  imports: [NgTemplateOutlet, RouterLink, RouterLinkActive, TranslateModule],
  templateUrl: './side-menu.component.html'
})
export class SideMenuComponent {
  protected readonly dashboardService = inject(DashboardService);

  readonly navItems: NavItem[] = [
    { route: '/overview', icon: 'icon-home', translationKey: 'NAV.OVERVIEW' },
    { route: '/investments', icon: 'icon-investments', translationKey: 'NAV.INVESTMENTS' },
    { route: '/savings', icon: 'icon-accounts', translationKey: 'NAV.SAVINGS' },
    { route: '/cash-flow', icon: 'icon-cashflow', translationKey: 'NAV.CASH_FLOW' },
    { route: '/debt', icon: 'icon-liabilities', translationKey: 'NAV.DEBT' },
    { route: '/balance', icon: 'icon-assets', translationKey: 'NAV.BALANCE' }
  ];
}
