import {
  Component,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { CRORE, MoneyPipe, formatShortMoney } from '../shared/money';
import { NoticeService } from '../shared/notice.service';

/** Gives every team the same budget. */
@Component({
  selector: 'app-budget-dialog',
  imports: [FormsModule, MoneyPipe],
  templateUrl: './budget-dialog.component.html',
  styles: `
    .chosen,
    .chosen:hover:enabled {
      border-color: var(--green);
      background: var(--green-tint);
      color: var(--green-dark);
    }
  `,
})
export class BudgetDialogComponent {
  private readonly adminService = inject(AdminService);
  private readonly notice = inject(NoticeService);

  readonly teams = input.required<Team[]>();
  readonly changed = output();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  protected readonly suggestions = [30, 40, 50, 100, 130];
  protected readonly crore = signal<number | null>(null);
  protected readonly budget = computed(() => Math.round((this.crore() ?? 0) * CRORE));
  /** Their budget cannot go below what they have spent. */
  protected readonly overLimit = computed(() =>
    this.budget() ? this.teams().filter((team) => team.spent > this.budget()) : [],
  );
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  open(): void {
    this.crore.set(null);
    this.error.set('');
    this.dialog().nativeElement.showModal();
  }

  protected save(): void {
    const budget = this.budget();
    if (budget <= 0 || this.overLimit().length || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.adminService.setBudgetOfAllTeams(budget).subscribe({
      next: () => {
        this.busy.set(false);
        this.dialog().nativeElement.close();
        this.notice.show(`Every team now has a budget of ${formatShortMoney(budget)}`);
        this.changed.emit();
      },
      error: (error) => {
        this.busy.set(false);
        this.error.set(errorMessage(error));
      },
    });
  }
}
