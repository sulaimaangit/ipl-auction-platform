import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';

import { Auction, CurrentAuction } from '../../models/auction.model';
import { Player } from '../../models/player.model';
import { Team } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { AuthService } from '../services/auth.service';
import { OrganizerService } from '../services/organizer.service';

@Component({
  selector: 'app-auction',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './auction.component.html',
  styleUrl: './auction.component.css',
})
export class AuctionComponent {
  private readonly auctionService = inject(AuctionService);
  private readonly organizerService = inject(OrganizerService);
  private readonly adminService = inject(AdminService);
  protected readonly auth = inject(AuthService);

  protected readonly isStaff = computed(() => this.auth.hasRole('ORGANIZER', 'ADMIN'));

  protected readonly auction = signal<Auction | null>(null);
  protected readonly loaded = signal(false);
  protected readonly connected = signal(true);
  protected readonly teams = signal<Team[]>([]);
  protected readonly unsoldPlayers = signal<Player[]>([]);
  protected readonly playerToAuction = signal<number | null>(null);
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  protected readonly live = computed(() => this.auction()?.status === 'LIVE');

  /** How far this computer's clock is ahead of the server's. */
  private readonly clockOffset = signal(0);
  private readonly now = signal(Date.now());
  protected readonly secondsLeft = computed(() => {
    const auction = this.auction();
    if (!auction) {
      return 0;
    }
    const serverNow = this.now() - this.clockOffset();
    return Math.max(0, Math.ceil((Date.parse(auction.endsAt) - serverNow) / 1000));
  });

  protected readonly myTeam = computed(() =>
    this.teams().find((team) => team.id === this.auth.user()?.teamId),
  );
  protected readonly leading = computed(() => {
    const team = this.myTeam();
    return team !== undefined && this.auction()?.highestTeamId === team.id;
  });

  /**
   * Never raised automatically when someone else bids: the button could change
   * just as it is clicked, and the user would bid more than they meant to.
   */
  protected readonly amount = signal<number | null>(null);
  protected readonly bidTooLow = computed(
    () => (this.amount() ?? 0) < (this.auction()?.minimumNextBid ?? 0),
  );
  protected readonly overBudget = computed(
    () => (this.amount() ?? 0) > (this.myTeam()?.remainingBudget ?? 0),
  );

  constructor() {
    this.auctionService
      .watch()
      .pipe(takeUntilDestroyed())
      .subscribe((update) => {
        this.connected.set(update !== null);
        if (update) {
          this.show(update);
        }
      });

    const timer = setInterval(() => this.now.set(Date.now()), 250);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected placeBid(auction: Auction): void {
    const amount = this.amount();
    if (amount !== null) {
      this.run(this.auctionService.placeBid(auction.id, amount));
    }
  }

  protected start(): void {
    const playerId = this.playerToAuction();
    if (playerId !== null) {
      this.run(this.auctionService.start(playerId));
    }
  }

  protected close(auction: Auction): void {
    this.run(this.auctionService.close(auction.id));
  }

  protected cancel(auction: Auction): void {
    if (confirm(`Cancel the auction of ${auction.player.name}? They will stay unsold.`)) {
      this.run(this.auctionService.cancel(auction.id));
    }
  }

  private show({ auction, serverTime }: CurrentAuction): void {
    const previous = this.auction();
    const firstUpdate = !this.loaded();
    this.now.set(Date.now());
    this.clockOffset.set(this.now() - Date.parse(serverTime));
    this.auction.set(auction);
    this.loaded.set(true);

    const isNewAuction = auction?.id !== previous?.id;
    if (isNewAuction) {
      this.amount.set(auction?.minimumNextBid ?? null);
      this.error.set('');
    }
    if (firstUpdate || isNewAuction || auction?.status !== previous?.status) {
      this.loadBudgetsAndPlayers();
    }
  }

  private loadBudgetsAndPlayers(): void {
    const onError = (error: unknown) => this.error.set(errorMessage(error));
    this.adminService.getTeams().subscribe({
      next: (teams) => this.teams.set(teams),
      error: onError,
    });
    if (this.isStaff()) {
      this.organizerService.getUnsoldPlayers().subscribe({
        next: (players) => {
          this.unsoldPlayers.set(players);
          if (!players.some((player) => player.id === this.playerToAuction())) {
            this.playerToAuction.set(players[0]?.id ?? null);
          }
        },
        error: onError,
      });
    }
  }

  /** The result is not used: the change itself arrives through the live stream. */
  private run(request: Observable<Auction>): void {
    this.busy.set(true);
    this.error.set('');
    request.subscribe({
      next: () => this.busy.set(false),
      error: (error) => {
        this.error.set(errorMessage(error));
        this.busy.set(false);
      },
    });
  }
}
