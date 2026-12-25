import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';

import { CATEGORIES, Player } from '../../models/player.model';
import { SquadLimits, Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuthService } from '../services/auth.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';
import { PurseComponent } from '../shared/purse.component';

/** A bidder's own page: who they bid for, what is left to spend and who they have bought. */
@Component({
  selector: 'app-my-team',
  imports: [RouterLink, MoneyPipe, CrestComponent, PurseComponent],
  templateUrl: './my-team.component.html',
  styleUrl: './my-team.component.css',
})
export class MyTeamComponent {
  private readonly adminService = inject(AdminService);
  protected readonly auth = inject(AuthService);

  private readonly teams = signal<Team[]>([]);
  private readonly players = signal<Player[]>([]);
  protected readonly limits = signal<SquadLimits | null>(null);
  protected readonly error = signal('');

  protected readonly team = computed(() =>
    this.teams().find((team) => team.id === this.auth.user()?.teamId),
  );
  protected readonly squad = computed(() =>
    this.players().filter((player) => player.teamId === this.team()?.id),
  );
  /** How many players of each kind, so gaps in the squad stand out. */
  protected readonly balance = computed(() =>
    CATEGORIES.map((category) => ({
      category,
      count: this.squad().filter((player) => player.category === category).length,
    })),
  );

  constructor() {
    // The user is set again whenever they return to this tab, so this also picks up new purchases.
    effect(() => {
      if (this.auth.user()?.teamId) {
        untracked(() => this.load());
      }
    });
  }

  private load(): void {
    const onError = (error: unknown) => this.error.set(errorMessage(error));
    this.adminService.getSquadLimits().subscribe({
      next: (limits) => this.limits.set(limits),
      error: onError,
    });
    this.adminService.getTeams().subscribe({
      next: (teams) => this.teams.set(teams),
      error: onError,
    });
    this.adminService.getPlayers().subscribe({
      next: (players) => this.players.set(players),
      error: onError,
    });
  }
}
