import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Player } from '../../models/player.model';
import { Team } from '../../models/team.model';
import { User } from '../../models/user.model';
import { errorMessage } from '../api';
import { PlayerComponent } from '../player/player.component';
import { AdminService } from '../services/admin.service';
import { TeamComponent } from '../team/team.component';
import { UsersComponent } from '../users/users.component';

@Component({
  selector: 'app-admin',
  imports: [RouterLink, TeamComponent, PlayerComponent, UsersComponent],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent {
  private readonly adminService = inject(AdminService);

  /** From the address (?tab=players), so reloading and the back button keep the tab. */
  readonly tab = input<string>();

  protected readonly teams = signal<Team[] | null>(null);
  protected readonly players = signal<Player[] | null>(null);
  protected readonly users = signal<User[] | null>(null);
  protected readonly error = signal('');

  protected readonly tabs = computed(() => [
    { id: 'teams', label: 'Teams', count: this.teams()?.length },
    { id: 'players', label: 'Players', count: this.players()?.length },
    { id: 'users', label: 'Users', count: this.users()?.length },
  ]);
  protected readonly activeTab = computed(
    () => this.tabs().find((tab) => tab.id === this.tab())?.id ?? 'teams',
  );

  /** What has to happen before the first auction makes sense. */
  protected readonly setupSteps = computed(() => {
    const teamsWithBidder = new Set(
      this.users()
        ?.filter((user) => user.active && user.teamId !== null)
        .map((user) => user.teamId),
    );
    return [
      { text: 'Add at least two teams', tab: 'teams', done: (this.teams()?.length ?? 0) >= 2 },
      { text: 'Add the players to sell', tab: 'players', done: !!this.players()?.length },
      {
        text: 'Give at least two teams a bidder',
        tab: 'users',
        done: teamsWithBidder.size >= 2,
      },
    ];
  });
  protected readonly loaded = computed(
    () => this.teams() !== null && this.players() !== null && this.users() !== null,
  );
  protected readonly ready = computed(() => this.setupSteps().every((step) => step.done));

  constructor() {
    this.loadTeams();
    this.loadPlayers();
  }

  /** Users show their team's name, so they are reloaded with the teams. */
  protected loadTeams(): void {
    this.adminService.getTeams().subscribe({
      next: (teams) => this.teams.set(teams),
      error: (error) => this.error.set(errorMessage(error)),
    });
    this.loadUsers();
  }

  protected loadPlayers(): void {
    this.adminService.getPlayers().subscribe({
      next: (players) => this.players.set(players),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  protected loadUsers(): void {
    this.adminService.getUsers().subscribe({
      next: (users) => this.users.set(users),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
