import { Component, DestroyRef, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { EMPTY, catchError, exhaustMap, filter, timer } from 'rxjs';

import { Auction } from '../../models/auction.model';
import { CATEGORIES, Player } from '../../models/player.model';
import { Team } from '../../models/team.model';
import { User, displayName } from '../../models/user.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';
import { PriceBoardComponent } from '../shared/price-board.component';
import { PurseComponent } from '../shared/purse.component';

const REFRESH_MS = 5000;
const TOP_BUYS = 5;
const NAMES_PER_CATEGORY = 3;

/** The home page after logging in: what is happening now, and how the auction is going. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, MoneyPipe, CrestComponent, PurseComponent, PriceBoardComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
})
export class DashboardComponent {
  private readonly auctionService = inject(AuctionService);
  private readonly adminService = inject(AdminService);
  private readonly destroyRef = inject(DestroyRef);

  readonly user = input.required<User>();
  protected readonly displayName = displayName;

  protected readonly auction = signal<Auction | null>(null);
  protected readonly loaded = signal(false);
  protected readonly teams = signal<Team[] | null>(null);
  protected readonly players = signal<Player[] | null>(null);
  protected readonly error = signal('');

  protected readonly live = computed(() => this.auction()?.status === 'LIVE');

  /** The most expensive first. */
  protected readonly sold = computed(() =>
    (this.players() ?? [])
      .filter((player) => player.sold)
      .sort((a, b) => (b.soldPrice ?? 0) - (a.soldPrice ?? 0)),
  );
  protected readonly topBuys = computed(() => this.sold().slice(0, TOP_BUYS));
  protected readonly spent = computed(() =>
    this.sold().reduce((total, player) => total + (player.soldPrice ?? 0), 0),
  );

  /** Who is left in each category, again the most expensive first. */
  protected readonly stillToCome = computed(() =>
    CATEGORIES.map((category) => {
      const players = (this.players() ?? [])
        .filter((player) => !player.sold && player.category === category)
        .sort((a, b) => b.biddingPrice - a.biddingPrice);
      const names = players.slice(0, NAMES_PER_CATEGORY).map((player) => player.name);
      const others = players.length - names.length;
      return {
        category,
        count: players.length,
        names: names.join(', ') + (others ? ` and ${others} more` : ''),
      };
    }).filter(({ count }) => count > 0),
  );

  constructor() {
    // Not the live stream: a browser only allows a few of those at once, and the auction page needs one.
    timer(0, REFRESH_MS)
      .pipe(
        filter(() => !document.hidden),
        exhaustMap(() =>
          this.auctionService.getCurrent().pipe(
            catchError((error) => {
              this.error.set(errorMessage(error));
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ auction }) => {
        const previous = this.auction();
        const changed = auction?.id !== previous?.id || auction?.status !== previous?.status;
        this.error.set('');
        this.auction.set(auction);
        if (changed || this.teams() === null || this.players() === null) {
          this.loadTeamsAndPlayers();
        }
        this.loaded.set(true);
      });
  }

  private loadTeamsAndPlayers(): void {
    const onError = (error: unknown) => this.error.set(errorMessage(error));
    this.adminService
      .getTeams()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (teams) => this.teams.set(teams), error: onError });
    this.adminService
      .getPlayers()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (players) => this.players.set(players), error: onError });
  }
}
