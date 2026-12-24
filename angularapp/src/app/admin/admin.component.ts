import { Component, inject, signal } from '@angular/core';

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
  imports: [TeamComponent, PlayerComponent, UsersComponent],
  templateUrl: './admin.component.html',
})
export class AdminComponent {
  private readonly adminService = inject(AdminService);

  protected readonly teams = signal<Team[]>([]);
  protected readonly players = signal<Player[]>([]);
  protected readonly users = signal<User[]>([]);
  protected readonly error = signal('');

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
