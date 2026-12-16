import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslateModule } from '@ngx-translate/core';
import { BalanceService } from '../../services/balance.service';
import { CategoryService } from '../../services/category.service';
import { ToastService } from '../../services/toast.service';
import { LiabilityItem, LiabilityRequest } from '../../models/balance.model';
import { ModalDialogComponent } from '../../shared/components/modal-dialog/modal-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { TagInputComponent } from '../../shared/components/tag-input/tag-input.component';
import { DataTableComponent } from '../../shared/components/data-table/data-table.component';
import { TableAction, TableColumn } from '../../shared/components/data-table/data-table.model';

interface DebtForm {
  name: string;
  categoryCode: string;
  amount: number | null;
  interestRate: number | null;
  remarks: string;
  tags: string;
}

@Component({
  selector: 'app-debt',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslateModule, ModalDialogComponent, ConfirmDialogComponent, TagInputComponent, DataTableComponent],
  templateUrl: './debt.component.html'
})
export class DebtComponent implements OnInit {
  protected readonly balanceService = inject(BalanceService);
  protected readonly categoryService = inject(CategoryService);
  private readonly toastService = inject(ToastService);

  readonly isFormOpen = signal(false);
  readonly formSubmitted = signal(false);
  readonly isSubmitting = signal(false);
  readonly editingId = signal<string | null>(null);
  readonly deleting = signal<LiabilityItem | null>(null);
  formData: DebtForm = this.emptyForm();

  readonly columns: TableColumn[] = [
    { key: 'name', label: 'Debt' },
    { key: 'categoryName', label: 'Type', type: 'badge' },
    { key: 'amount', label: 'Outstanding', type: 'currency' },
    { key: 'interestRate', label: 'Interest' }
  ];

  readonly actions: TableAction<LiabilityItem>[] = [
    { id: 'edit', icon: 'icon-edit', title: 'Edit debt', variant: 'icon' },
    { id: 'delete', icon: 'icon-trash', title: 'Delete debt', variant: 'icon', tone: 'danger' }
  ];

  ngOnInit(): void {
    this.balanceService.loadLiabilities().subscribe();
    this.balanceService.loadSummary().subscribe();
    this.categoryService.loadCategories('LIABILITY').subscribe();
  }

  onAction(event: { actionId: string; row: LiabilityItem }): void {
    if (event.actionId === 'edit') this.openForm(event.row);
    if (event.actionId === 'delete') this.deleting.set(event.row);
  }

  openForm(debt?: LiabilityItem): void {
    this.editingId.set(debt?.id ?? null);
    this.formSubmitted.set(false);
    this.formData = debt
      ? {
          name: debt.name,
          categoryCode: debt.categoryCode,
          amount: debt.amount,
          interestRate: debt.interestRate,
          remarks: debt.remarks ?? '',
          tags: debt.tags ?? ''
        }
      : this.emptyForm();
    this.isFormOpen.set(true);
  }

  closeForm(): void {
    this.isFormOpen.set(false);
  }

  isValid(): boolean {
    const f = this.formData;
    return !!f.name.trim() && !!f.categoryCode && f.amount != null && f.amount > 0
      && f.interestRate != null && f.interestRate >= 0 && f.interestRate <= 100;
  }

  save(): void {
    this.formSubmitted.set(true);
    if (!this.isValid()) return;
    this.isSubmitting.set(true);
    const id = this.editingId();
    const body = this.formData as LiabilityRequest;
    (id ? this.balanceService.updateLiability(id, body) : this.balanceService.addLiability(body)).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.closeForm();
        this.toastService.showToast(id ? 'Debt updated.' : 'Debt added.', 'success');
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
    this.balanceService.deleteLiability(target.id).subscribe({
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

  private emptyForm(): DebtForm {
    return {
      name: '',
      categoryCode: this.categoryService.categories()[0]?.code ?? '',
      amount: null,
      interestRate: null,
      remarks: '',
      tags: ''
    };
  }
}
