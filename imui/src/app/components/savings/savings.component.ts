import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslateModule } from '@ngx-translate/core';
import { SavingService } from '../../services/saving.service';
import { CategoryService } from '../../services/category.service';
import { CashFlowService } from '../../services/cash-flow.service';
import { ToastService } from '../../services/toast.service';
import { Saving, SavingRequest } from '../../models/saving.model';
import { ModalDialogComponent } from '../../shared/components/modal-dialog/modal-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { TagInputComponent } from '../../shared/components/tag-input/tag-input.component';
import { DataTableComponent } from '../../shared/components/data-table/data-table.component';
import { TableAction, TableColumn } from '../../shared/components/data-table/data-table.model';

/** Today as yyyy-MM-dd in the user's own time zone (toISOString would give the UTC date). */
function localToday(): string {
  const now = new Date();
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

@Component({
  selector: 'app-savings',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, TranslateModule, ModalDialogComponent, ConfirmDialogComponent, TagInputComponent, DataTableComponent],
  templateUrl: './savings.component.html'
})
export class SavingsComponent implements OnInit {
  protected readonly savingService = inject(SavingService);
  protected readonly categoryService = inject(CategoryService);
  private readonly cashFlowService = inject(CashFlowService);
  private readonly toastService = inject(ToastService);

  readonly today = localToday();
  readonly savedThisMonth = signal(0);
  readonly isFormOpen = signal(false);
  readonly formSubmitted = signal(false);
  readonly isSubmitting = signal(false);
  readonly editingId = signal<string | null>(null);
  readonly deleting = signal<Saving | null>(null);
  formData: SavingRequest = this.emptyForm();

  readonly columns: TableColumn[] = [
    { key: 'name', label: 'Account' },
    { key: 'categoryName', label: 'Type', type: 'badge' },
    { key: 'amount', label: 'Balance', type: 'currency' },
    { key: 'interestRate', label: 'Interest' },
    { key: 'savingDate', label: 'Since', type: 'date' },
    { key: 'maturityDate', label: 'Matures', type: 'date' }
  ];

  readonly actions: TableAction<Saving>[] = [
    { id: 'edit', icon: 'icon-edit', title: 'Edit saving', variant: 'icon' },
    { id: 'delete', icon: 'icon-trash', title: 'Delete saving', variant: 'icon', tone: 'danger' }
  ];

  ngOnInit(): void {
    this.savingService.loadSavings().subscribe();
    this.categoryService.loadCategories('SAVING').subscribe();
    const now = new Date();
    this.cashFlowService.loadSummary(now.getFullYear(), now.getMonth() + 1)
      .subscribe(summary => this.savedThisMonth.set(summary.netCashFlow ?? 0));
  }

  onAction(event: { actionId: string; row: Saving }): void {
    if (event.actionId === 'edit') this.openForm(event.row);
    if (event.actionId === 'delete') this.deleting.set(event.row);
  }

  openForm(saving?: Saving): void {
    this.editingId.set(saving?.id ?? null);
    this.formSubmitted.set(false);
    this.formData = saving
      ? {
          name: saving.name,
          categoryCode: saving.categoryCode,
          amount: saving.amount,
          interestRate: saving.interestRate,
          savingDate: saving.savingDate,
          maturityDate: saving.maturityDate,
          remarks: saving.remarks ?? '',
          tags: saving.tags ?? ''
        }
      : this.emptyForm();
    this.isFormOpen.set(true);
  }

  closeForm(): void {
    this.isFormOpen.set(false);
  }

  isValid(): boolean {
    const f = this.formData;
    return !!f.name.trim() && !!f.categoryCode && f.amount != null && f.amount >= 0 && !!f.savingDate && f.savingDate <= this.today;
  }

  save(): void {
    this.formSubmitted.set(true);
    if (!this.isValid()) return;
    this.isSubmitting.set(true);
    const id = this.editingId();
    const body: SavingRequest = { ...this.formData, maturityDate: this.formData.maturityDate || null };
    (id ? this.savingService.updateSaving(id, body) : this.savingService.createSaving(body)).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.closeForm();
        this.toastService.showToast(id ? 'Saving updated.' : 'Saving added.', 'success');
      },
      error: () => {
        this.isSubmitting.set(false);
        this.toastService.showToast('Could not save. Please check the details and try again.', 'danger');
      }
    });
  }

  confirmDelete(): void {
    const target = this.deleting();
    if (!target) return;
    this.isSubmitting.set(true);
    this.savingService.deleteSaving(target.id).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.deleting.set(null);
        this.toastService.showToast(`Deleted '${target.name}'.`, 'success');
      },
      error: () => {
        this.isSubmitting.set(false);
        this.toastService.showToast('Could not delete. Please try again.', 'danger');
      }
    });
  }

  private emptyForm(): SavingRequest {
    return {
      name: '',
      categoryCode: this.categoryService.categories()[0]?.code ?? '',
      amount: null,
      interestRate: null,
      savingDate: localToday(),
      maturityDate: null,
      remarks: '',
      tags: ''
    };
  }
}
