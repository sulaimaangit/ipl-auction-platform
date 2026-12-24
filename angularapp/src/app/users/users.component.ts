import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Team } from '../../models/team.model';
import { ROLES, Role, User } from '../../models/user.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';

@Component({
  selector: 'app-users',
  imports: [FormsModule],
  templateUrl: './users.component.html',
})
export class UsersComponent {
  private readonly adminService = inject(AdminService);

  readonly users = input.required<User[]>();
  readonly teams = input.required<Team[]>();
  readonly changed = output();

  protected readonly roles = ROLES;
  protected readonly editingId = signal<number | null>(null);
  protected readonly role = signal<Role>('BIDDER');
  protected readonly teamId = signal<number | null>(null);
  protected readonly error = signal('');

  protected edit(user: User): void {
    this.editingId.set(user.id);
    this.role.set(user.role);
    this.teamId.set(user.teamId);
    this.error.set('');
  }

  protected cancel(): void {
    this.editingId.set(null);
    this.error.set('');
  }

  protected save(user: User): void {
    const teamId = this.role() === 'BIDDER' ? this.teamId() : null;
    this.adminService.updateAccess(user.id, this.role(), teamId).subscribe({
      next: () => {
        this.cancel();
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
