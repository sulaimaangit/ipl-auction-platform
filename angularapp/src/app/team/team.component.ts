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
import { FormsModule, NgForm } from '@angular/forms';

import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
import { CrestComponent } from '../shared/crest.component';
import { CRORE, MoneyPipe } from '../shared/money';
import { NoticeService } from '../shared/notice.service';
import { PurseComponent } from '../shared/purse.component';
import { BudgetDialogComponent } from './budget-dialog.component';

@Component({
  selector: 'app-team',
  imports: [FormsModule, MoneyPipe, CrestComponent, PurseComponent, BudgetDialogComponent],
  templateUrl: './team.component.html',
})
export class TeamComponent {
  private readonly adminService = inject(AdminService);
  private readonly confirm = inject(ConfirmService);
  private readonly notice = inject(NoticeService);

  readonly teams = input.required<Team[]>();
  readonly changed = output();

  private readonly form = viewChild.required(NgForm);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  /** The team being edited, or null when the form creates a new one. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly name = signal('');
  protected readonly crore = signal<number | null>(null);
  protected readonly maximumBudget = computed(() => Math.round((this.crore() ?? 0) * CRORE));
  protected readonly added = signal('');
  protected readonly formError = signal('');
  protected readonly error = signal('');

  protected add(): void {
    this.clearForm();
    // When all teams have the same budget, a new one most likely gets it too.
    const [first, ...others] = this.teams();
    if (first && others.every((team) => team.maximumBudget === first.maximumBudget)) {
      this.crore.set(first.maximumBudget / CRORE);
    }
    this.dialog().nativeElement.showModal();
  }

  protected edit(team: Team): void {
    this.clearForm();
    this.editingId.set(team.id);
    this.name.set(team.name);
    this.crore.set(team.maximumBudget / CRORE);
    this.dialog().nativeElement.showModal();
  }

  protected save(): void {
    const id = this.editingId();
    const name = this.name();
    const crore = this.crore();
    const maximumBudget = this.maximumBudget();
    this.adminService.saveTeam(id, { name, maximumBudget }).subscribe({
      next: () => {
        this.clearForm();
        if (id === null) {
          // Stays open: teams are usually added one after another, with the same budget.
          this.added.set(name);
          this.crore.set(crore);
        } else {
          this.dialog().nativeElement.close();
          this.notice.show(`${name} saved`);
        }
        this.changed.emit();
      },
      error: (error) => this.formError.set(errorMessage(error)),
    });
  }

  protected async delete(team: Team): Promise<void> {
    const goAhead = await this.confirm.ask({
      title: `Delete ${team.name}?`,
      detail: 'Its bidders keep their accounts, but will need another team.',
      action: 'Delete team',
    });
    if (!goAhead) {
      return;
    }
    this.error.set('');
    this.adminService.deleteTeam(team.id).subscribe({
      next: () => {
        this.notice.show(`${team.name} deleted`);
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  private clearForm(): void {
    this.editingId.set(null);
    this.name.set('');
    this.crore.set(null);
    this.added.set('');
    this.formError.set('');
    // Otherwise the emptied fields are marked as mistakes.
    this.form().control.markAsUntouched();
  }
}
