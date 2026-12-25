import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, effect, inject, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';

import { Auction, CurrentAuction } from '../../models/auction.model';
import { CATEGORIES, Player, filterPlayers } from '../../models/player.model';
import { SquadLimits, Team, squadProblem, teamIdsByName } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { AuthService } from '../services/auth.service';
import { ConfirmService } from '../shared/confirm.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';
import { PriceBoardComponent } from '../shared/price-board.component';
import { PurseComponent } from '../shared/purse.component';
import { quickBids } from './quick-bids';

@Component({
  selector: 'app-auction',
  imports: [
    FormsModule,
    RouterLink,
    DatePipe,
    MoneyPipe,
    CrestComponent,
    PriceBoardComponent,
    PurseComponent,
  ],
  templateUrl: './auction.component.html',
  styleUrl: './auction.component.css',
})
export class AuctionComponent {
  private readonly auctionService = inject(AuctionService);
  private readonly adminService = inject(AdminService);
  private readonly confirm = inject(ConfirmService);
  protected readonly auth = inject(AuthService);

  protected readonly isStaff = computed(() => this.auth.hasRole('ORGANIZER', 'ADMIN'));

  protected readonly auction = signal<Auction | null>(null);
  protected readonly loaded = signal(false);
  protected readonly connected = signal(true);
  protected readonly teams = signal<Team[]>([]);
  protected readonly players = signal<Player[]>([]);
  protected readonly playersLoaded = signal(false);
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  protected readonly live = computed(() => this.auction()?.status === 'LIVE');

  /** How far this computer's clock is ahead of the server's. */
  private readonly clockOffset = signal(0);
  private readonly now = signal(Date.now());
  private readonly millisecondsLeft = computed(() => {
    const auction = this.auction();
    return auction
      ? Math.max(0, Date.parse(auction.endsAt) - (this.now() - this.clockOffset()))
      : 0;
  });
  protected readonly secondsLeft = computed(() => Math.ceil(this.millisecondsLeft() / 1000));
  /** From 1 at the start to 0 at the end. */
  protected readonly shareOfTimeLeft = computed(() => {
    const auction = this.auction();
    return auction
      ? Math.min(
          1,
          this.millisecondsLeft() / (Date.parse(auction.endsAt) - Date.parse(auction.startedAt)),
        )
      : 0;
  });

  private readonly teamIds = computed(() => teamIdsByName(this.teams()));
  protected readonly myTeam = computed(() =>
    this.teams().find((team) => team.id === this.auth.user()?.teamId),
  );
  /** While live: my team has the highest bid. Once sold: my team bought the player. */
  protected readonly leading = computed(() => {
    const team = this.myTeam();
    return team !== undefined && this.auction()?.highestTeamId === team.id;
  });
  protected readonly outbid = computed(
    () =>
      !this.leading() &&
      (this.auction()?.bids.some((bid) => bid.teamName === this.myTeam()?.name) ?? false),
  );

  /**
   * Never raised automatically when someone else bids: the button could change
   * just as it is clicked, and the user would bid more than they meant to.
   */
  protected readonly amount = signal<number | null>(null);
  protected readonly quickBids = computed(() => quickBids(this.auction()?.minimumNextBid ?? 0));
  protected readonly bidTooLow = computed(
    () => (this.amount() ?? 0) < (this.auction()?.minimumNextBid ?? 0),
  );
  protected readonly budget = computed(() => this.myTeam()?.remainingBudget ?? 0);
  protected readonly overBudget = computed(() => (this.amount() ?? 0) > this.budget());
  protected readonly pricedOut = computed(
    () => (this.auction()?.minimumNextBid ?? 0) > this.budget(),
  );

  private readonly squadLimits = signal<SquadLimits | null>(null);
  protected readonly squadProblem = computed(() => {
    const team = this.myTeam();
    const auction = this.auction();
    return team && auction ? squadProblem(team, auction.player, this.squadLimits()) : '';
  });

  protected readonly categories = CATEGORIES;
  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly waitingPlayers = computed(() =>
    this.players().filter(
      (player) => !player.sold && !(this.live() && player.id === this.auction()?.player.id),
    ),
  );
  protected readonly matchingPlayers = computed(() =>
    filterPlayers(this.waitingPlayers(), this.search(), this.category()),
  );

  constructor() {
    this.auctionService
      .watch()
      .pipe(takeUntilDestroyed())
      .subscribe((update) => {
        const reconnected = update !== null && !this.connected();
        this.connected.set(update !== null);
        if (update) {
          this.show(update, reconnected);
        }
      });

    const timer = setInterval(() => this.now.set(Date.now()), 250);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));

    this.adminService.getSquadLimits().subscribe({
      next: (limits) => this.squadLimits.set(limits),
      // The backend still refuses such a bid, and says why.
      error: () => undefined,
    });

    // Also when an admin gives this user a team while the page is open.
    effect(() => {
      this.auth.user()?.teamId;
      untracked(() => this.loadTeamsAndPlayers());
    });
  }

  protected teamId(name: string): number | undefined {
    return this.teamIds().get(name);
  }

  protected placeBid(auction: Auction): void {
    const amount = this.amount();
    // The Enter key submits the form even when there is no button for it.
    if (amount !== null && !this.bidTooLow() && !this.overBudget() && !this.busy()) {
      this.run(this.auctionService.placeBid(auction.id, amount));
    }
  }

  protected start(player: Player): void {
    this.run(this.auctionService.start(player.id));
  }

  protected close(auction: Auction): void {
    this.run(this.auctionService.close(auction.id));
  }

  protected async cancel(auction: Auction): Promise<void> {
    const goAhead = await this.confirm.ask({
      title: `Cancel this auction?`,
      detail: `All bids are dropped and ${auction.player.name} stays unsold.`,
      action: 'Cancel auction',
    });
    if (goAhead) {
      this.run(this.auctionService.cancel(auction.id));
    }
  }

  private show({ auction, serverTime }: CurrentAuction, reconnected: boolean): void {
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
    // Every update but a bid can mean other budgets or players.
    const isNewBid = !isNewAuction && auction?.bids.length !== previous?.bids.length;
    if (!firstUpdate && (!isNewBid || reconnected || auction?.status !== previous?.status)) {
      this.loadTeamsAndPlayers();
    }
  }

  private loadTeamsAndPlayers(): void {
    const onError = (error: unknown) => this.error.set(errorMessage(error));
    this.adminService.getTeams().subscribe({
      next: (teams) => this.teams.set(teams),
      error: onError,
    });
    this.adminService.getPlayers().subscribe({
      next: (players) => {
        this.players.set(players);
        this.playersLoaded.set(true);
      },
      error: onError,
    });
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
