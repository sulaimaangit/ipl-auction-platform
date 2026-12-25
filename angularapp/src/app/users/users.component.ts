import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';

import { Team } from '../../models/team.model';
import { ROLES, ROLE_NAMES, Role, User, UserDetails } from '../../models/user.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuthService } from '../services/auth.service';
import { ConfirmService } from '../shared/confirm.service';
import { NewPasswordComponent } from '../shared/new-password.component';
import { NoticeService } from '../shared/notice.service';
import { UserDetailsFormComponent } from '../shared/user-details-form.component';

const ROLE_INFO: Record<Role, { withArticle: string; powers: string }> = {
  BIDDER: {
    withArticle: 'a bidder',
    powers: 'They can watch auctions, and bid once you give them a team.',
  },
  ORGANIZER: {
    withArticle: 'an organizer',
    powers: 'They can run auctions and manage squads, but not bid.',
  },
  ADMIN: {
    withArticle: 'an admin',
    powers: 'They can change everything, including your own access, but not bid.',
  },
};

@Component({
  selector: 'app-users',
  imports: [FormsModule, UserDetailsFormComponent, NewPasswordComponent],
  templateUrl: './users.component.html',
  styleUrl: './users.component.css',
})
export class UsersComponent {
  private readonly adminService = inject(AdminService);
  private readonly confirm = inject(ConfirmService);
  private readonly notice = inject(NoticeService);
  private readonly injector = inject(Injector);
  private readonly auth = inject(AuthService);

  readonly users = input.required<User[]>();
  readonly teams = input.required<Team[]>();
  readonly changed = output();

  protected readonly roles = ROLES;
  protected readonly roleNames = ROLE_NAMES;
  protected readonly error = signal('');

  protected readonly withoutTeam = computed(
    () =>
      this.users().filter((user) => user.active && user.role === 'BIDDER' && user.teamId === null)
        .length,
  );

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly editing = signal<User | null>(null);
  protected readonly detailsError = signal('');

  /** Admins change their own password on their profile page, and cannot shut themselves out. */
  protected readonly editingSelf = computed(() => this.editing()?.id === this.auth.user()?.id);
  protected readonly settingPassword = signal(false);
  protected readonly newPassword = signal('');
  protected readonly accountError = signal('');

  protected edit(user: User): void {
    this.detailsError.set('');
    this.accountError.set('');
    this.settingPassword.set(false);
    this.newPassword.set('');
    this.editing.set(user);
    // The form has to be there first, so that its first field gets the focus.
    afterNextRender(() => this.dialog().nativeElement.showModal(), { injector: this.injector });
  }

  protected saveDetails(user: User, details: UserDetails): void {
    this.detailsError.set('');
    this.adminService.updateUserDetails(user.id, details).subscribe({
      next: (saved) => {
        this.dialog().nativeElement.close();
        this.notice.show(`${saved.username} saved`);
        this.changed.emit();
      },
      error: (error) => this.detailsError.set(errorMessage(error)),
    });
  }

  protected resetPassword(user: User): void {
    this.changeAccount(
      this.adminService.resetPassword(user.id, this.newPassword()),
      `${user.username} has a new password`,
    );
  }

  protected async setActive(user: User, active: boolean): Promise<void> {
    const goAhead =
      active ||
      (await this.confirm.ask({
        title: `Disable ${user.username}?`,
        detail: 'They are logged out and cannot log in again until you enable the account.',
        action: 'Disable account',
      }));
    if (goAhead) {
      this.changeAccount(
        this.adminService.setActive(user.id, active),
        `${user.username} is ${active ? 'enabled' : 'disabled'}`,
      );
    }
  }

  protected async delete(user: User): Promise<void> {
    const goAhead = await this.confirm.ask({
      title: `Delete ${user.username}?`,
      detail: 'This cannot be undone.',
      action: 'Delete account',
    });
    if (goAhead) {
      this.changeAccount(this.adminService.deleteUser(user.id), `${user.username} deleted`);
    }
  }

  private changeAccount(request: Observable<unknown>, result: string): void {
    this.accountError.set('');
    request.subscribe({
      next: () => {
        this.dialog().nativeElement.close();
        this.notice.show(result);
        this.changed.emit();
      },
      error: (error) => this.accountError.set(errorMessage(error)),
    });
  }

  protected contactDetails(user: User): string {
    return [user.fullName, user.email, user.phone].filter(Boolean).join(', ');
  }

  protected async changeRole(user: User, select: HTMLSelectElement): Promise<void> {
    const role = select.value as Role;
    const { withArticle, powers } = ROLE_INFO[role];
    const goAhead = await this.confirm.ask({
      title: `Make ${user.username} ${withArticle}?`,
      detail: powers,
      action: 'Change role',
    });
    if (!goAhead) {
      select.value = user.role;
      return;
    }
    this.save(user, role, null, `${user.username} is now ${withArticle}`, () => {
      select.value = user.role;
    });
  }

  protected changeTeam(user: User, select: HTMLSelectElement): void {
    const team = this.teams().find(({ id }) => id === Number(select.value));
    const result = team
      ? `${user.username} now bids for ${team.name}`
      : `${user.username} no longer has a team`;
    this.save(user, user.role, team?.id ?? null, result, () => {
      select.value = String(user.teamId ?? '');
    });
  }

  private save(
    user: User,
    role: Role,
    teamId: number | null,
    result: string,
    putBack: () => void,
  ): void {
    this.error.set('');
    this.adminService.updateAccess(user.id, role, teamId).subscribe({
      next: () => {
        this.notice.show(result);
        this.changed.emit();
      },
      error: (error) => {
        putBack();
        this.error.set(errorMessage(error));
      },
    });
  }
}
