import { Component, ElementRef, inject, input, output, signal, viewChild } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';

import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
import { CrestComponent } from '../shared/crest.component';
import { NoticeService } from '../shared/notice.service';
import { PurseComponent } from '../shared/purse.component';

@Component({
  selector: 'app-team',
  imports: [FormsModule, CrestComponent, PurseComponent],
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
  protected readonly maximumBudget = signal<number | null>(null);
  protected readonly added = signal('');
  protected readonly formError = signal('');
  protected readonly error = signal('');

  protected add(): void {
    this.clearForm();
    this.dialog().nativeElement.showModal();
  }

  protected edit(team: Team): void {
    this.clearForm();
    this.editingId.set(team.id);
    this.name.set(team.name);
    this.maximumBudget.set(team.maximumBudget);
    this.dialog().nativeElement.showModal();
  }

  protected save(): void {
    const id = this.editingId();
    const name = this.name();
    const maximumBudget = this.maximumBudget();
    if (maximumBudget === null) {
      return;
    }
    this.adminService.saveTeam(id, { name, maximumBudget }).subscribe({
      next: () => {
        this.clearForm();
        if (id === null) {
          // Stays open: teams are usually added one after another.
          this.added.set(name);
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
    this.maximumBudget.set(null);
    this.added.set('');
    this.formError.set('');
    // Otherwise the emptied fields are marked as mistakes.
    this.form().control.markAsUntouched();
  }
}
