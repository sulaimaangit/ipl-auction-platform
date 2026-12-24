import { DecimalPipe } from '@angular/common';
import { Component, inject, input, output, signal, viewChild } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';

import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';

@Component({
  selector: 'app-team',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './team.component.html',
})
export class TeamComponent {
  private readonly adminService = inject(AdminService);

  readonly teams = input.required<Team[]>();
  readonly changed = output();

  private readonly form = viewChild.required(NgForm);

  /** The team being edited, or null when the form creates a new one. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly name = signal('');
  protected readonly maximumBudget = signal<number | null>(null);
  protected readonly error = signal('');

  protected edit(team: Team): void {
    this.editingId.set(team.id);
    this.name.set(team.name);
    this.maximumBudget.set(team.maximumBudget);
    this.error.set('');
  }

  protected clearForm(): void {
    this.editingId.set(null);
    this.name.set('');
    this.maximumBudget.set(null);
    this.error.set('');
    // Otherwise the emptied fields are marked as mistakes.
    this.form().control.markAsUntouched();
  }

  protected save(): void {
    const maximumBudget = this.maximumBudget();
    if (maximumBudget === null) {
      return;
    }
    this.adminService.saveTeam(this.editingId(), { name: this.name(), maximumBudget }).subscribe({
      next: () => {
        this.clearForm();
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  protected delete(team: Team): void {
    if (!confirm(`Delete ${team.name}?`)) {
      return;
    }
    this.adminService.deleteTeam(team.id).subscribe({
      next: () => {
        this.clearForm();
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
