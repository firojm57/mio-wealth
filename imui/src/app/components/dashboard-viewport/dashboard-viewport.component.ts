import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { BalanceService } from '../../services/balance.service';
import { InvestmentService } from '../../services/investment.service';
import { CashFlowService } from '../../services/cash-flow.service';
import { CashTransaction } from '../../models/cash-flow.model';

/** Share of a total as a percentage, 0 when the total is 0. */
const share = (part: number, total: number) => (total > 0 ? (part / total) * 100 : 0);

@Component({
  selector: 'app-dashboard-viewport',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, DecimalPipe, RouterLink, TranslateModule],
  templateUrl: './dashboard-viewport.component.html'
})
export class DashboardViewportComponent implements OnInit {
  private readonly balanceService = inject(BalanceService);
  private readonly investmentService = inject(InvestmentService);
  private readonly cashFlowService = inject(CashFlowService);

  protected readonly balance = this.balanceService;
  protected readonly investments = this.investmentService.summary;
  protected readonly month = this.cashFlowService.summary;
  protected readonly recent = signal<CashTransaction[]>([]);

  protected readonly investedValue = computed(() => this.investments().currentPortfolioValue);
  protected readonly savingsValue = computed(() => Math.max(0, this.balance.totalAssets() - this.investedValue()));

  protected readonly assetGroups = computed(() =>
    (this.balance.summary()?.assetsByCategory ?? []).map(g => ({ ...g, share: share(g.amount, this.balance.totalAssets()) })));

  protected readonly spendingGroups = computed(() =>
    (this.month()?.expenseByCategory ?? []).map(g => ({ ...g, share: share(g.amount, this.month()?.totalExpense ?? 0) })));

  protected readonly bars = computed(() => {
    const trends = this.cashFlowService.trends();
    const max = Math.max(0, ...trends.flatMap(t => [t.income, t.expense]));
    return trends.map(t => {
      const [year, month] = t.month.split('-').map(Number);
      return { ...t, date: new Date(year, month - 1, 1), incomeHeight: share(t.income, max), expenseHeight: share(t.expense, max) };
    });
  });

  ngOnInit(): void {
    const now = new Date();
    this.balanceService.loadSummary().subscribe();
    this.investmentService.loadSummary().subscribe();
    this.cashFlowService.loadSummary(now.getFullYear(), now.getMonth() + 1).subscribe();
    this.cashFlowService.loadTrends(6).subscribe();
    this.cashFlowService.recent(5).subscribe(page => this.recent.set(page.content));
  }
}
