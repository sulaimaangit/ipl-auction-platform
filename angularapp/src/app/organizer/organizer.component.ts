import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';

import { CATEGORIES, Player, filterPlayers } from '../../models/player.model';
import { SquadLimits, Team, squadProblem } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { OrganizerService } from '../services/organizer.service';
import { ConfirmService } from '../shared/confirm.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe, formatMoney } from '../shared/money';
import { NoticeService } from '../shared/notice.service';
import { PurseComponent } from '../shared/purse.component';

@Component({
  selector: 'app-organizer',
  imports: [FormsModule, MoneyPipe, CrestComponent, PurseComponent],
  templateUrl: './organizer.component.html',
  styleUrl: './organizer.component.css',
})
export class OrganizerComponent {
  private readonly organizerService = inject(OrganizerService);
  private readonly adminService = inject(AdminService);
  private readonly auctionService = inject(AuctionService);
  private readonly confirm = inject(ConfirmService);
  private readonly notice = inject(NoticeService);
  private readonly router = inject(Router);

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  protected readonly teams = signal<Team[]>([]);
  protected readonly players = signal<Player[]>([]);
  protected readonly loaded = signal(false);
  protected readonly error = signal('');

  protected readonly categories = CATEGORIES;
  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly unsold = computed(() => this.players().filter((player) => !player.sold));
  protected readonly shownPlayers = computed(() =>
    filterPlayers(this.unsold(), this.search(), this.category()),
  );
  protected readonly squads = computed(() =>
    this.teams().map((team) => ({
      team,
      players: this.players().filter((player) => player.teamId === team.id),
    })),
  );

  private readonly squadLimits = signal<SquadLimits | null>(null);
  /** Who can buy the player: they need the money and a place in the squad. */
  protected readonly buyers = computed(() => {
    const player = this.selling();
    return this.teams().map((team) => ({
      team,
      canBuy:
        player !== null &&
        team.remainingBudget >= player.biddingPrice &&
        !squadProblem(team, player, this.squadLimits()),
      squadFull: player !== null && !!squadProblem(team, player, this.squadLimits()),
    }));
  });

  /** The player whose buyer is being chosen. */
  protected readonly selling = signal<Player | null>(null);

  constructor() {
    this.reload();
    this.run(this.adminService.getSquadLimits(), (limits) => this.squadLimits.set(limits));
  }

  protected startAuction(player: Player): void {
    this.run(this.auctionService.start(player.id), () => void this.router.navigate(['/auction']));
  }

  protected chooseBuyer(player: Player): void {
    this.selling.set(player);
    this.dialog().nativeElement.showModal();
  }

  protected sell(player: Player, team: Team): void {
    this.dialog().nativeElement.close();
    this.run(this.organizerService.assignPlayerToTeam(team.id, player.id), () => {
      this.notice.show(`${player.name} sold to ${team.name}`);
      this.reload();
    });
  }

  protected async release(player: Player): Promise<void> {
    const price = formatMoney(player.soldPrice ?? 0);
    const goAhead = await this.confirm.ask({
      title: `Release ${player.name}?`,
      detail: `${player.teamName} gets ${price} back, and ${player.name} can be sold again.`,
      action: 'Release player',
    });
    if (goAhead) {
      this.run(this.organizerService.releasePlayerFromTeam(player.id), () => {
        this.notice.show(`${player.name} released`);
        this.reload();
      });
    }
  }

  private reload(): void {
    this.run(this.adminService.getTeams(), (teams) => this.teams.set(teams));
    this.run(this.adminService.getPlayers(), (players) => {
      this.players.set(players);
      this.loaded.set(true);
    });
  }

  private run<T>(request: Observable<T>, onSuccess: (result: T) => void): void {
    this.error.set('');
    request.subscribe({
      next: onSuccess,
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
