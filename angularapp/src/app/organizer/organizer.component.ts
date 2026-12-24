import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';

import { CATEGORIES, Player } from '../../models/player.model';
import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AuctionService } from '../services/auction.service';
import { OrganizerService } from '../services/organizer.service';

@Component({
  selector: 'app-organizer',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './organizer.component.html',
})
export class OrganizerComponent {
  private readonly organizerService = inject(OrganizerService);
  private readonly auctionService = inject(AuctionService);
  private readonly router = inject(Router);

  protected readonly categories = ['All', ...CATEGORIES];
  protected readonly category = signal('All');
  protected readonly unsoldPlayers = signal<Player[]>([]);
  protected readonly teams = signal<Team[]>([]);
  protected readonly selectedTeam = signal<Team | null>(null);
  protected readonly teamPlayers = signal<Player[]>([]);
  protected readonly error = signal('');

  constructor() {
    this.reload();
  }

  protected filterBy(category: string): void {
    this.category.set(category);
    this.reload();
  }

  protected startAuction(player: Player): void {
    this.run(this.auctionService.start(player.id), () => void this.router.navigate(['/auction']));
  }

  protected assign(player: Player, teamId: string): void {
    this.run(this.organizerService.assignPlayerToTeam(Number(teamId), player.id), () =>
      this.reload(),
    );
  }

  protected release(player: Player): void {
    this.run(this.organizerService.releasePlayerFromTeam(player.id), () => this.reload());
  }

  protected showTeam(team: Team): void {
    this.selectedTeam.set(team);
    this.run(this.organizerService.getPlayersByTeamId(team.id), (players) =>
      this.teamPlayers.set(players),
    );
  }

  private reload(): void {
    this.run(this.organizerService.getUnsoldPlayers(this.category()), (players) =>
      this.unsoldPlayers.set(players),
    );
    this.run(this.organizerService.getAllTeams(), (teams) => this.teams.set(teams));
    const team = this.selectedTeam();
    if (team) {
      this.showTeam(team);
    }
  }

  private run<T>(request: Observable<T>, onSuccess: (result: T) => void): void {
    this.error.set('');
    request.subscribe({
      next: onSuccess,
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
