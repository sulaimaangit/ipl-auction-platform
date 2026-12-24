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

import { Team } from '../../models/team.model';
import { ROLES, ROLE_NAMES, Role, User, UserDetails } from '../../models/user.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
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
  imports: [UserDetailsFormComponent],
  templateUrl: './users.component.html',
  styleUrl: './users.component.css',
})
export class UsersComponent {
  private readonly adminService = inject(AdminService);
  private readonly confirm = inject(ConfirmService);
  private readonly notice = inject(NoticeService);
  private readonly injector = inject(Injector);

  readonly users = input.required<User[]>();
  readonly teams = input.required<Team[]>();
  readonly changed = output();

  protected readonly roles = ROLES;
  protected readonly roleNames = ROLE_NAMES;
  protected readonly error = signal('');

  protected readonly withoutTeam = computed(
    () => this.users().filter((user) => user.role === 'BIDDER' && user.teamId === null).length,
  );

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly editing = signal<User | null>(null);
  protected readonly detailsError = signal('');

  protected edit(user: User): void {
    this.detailsError.set('');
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
