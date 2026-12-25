import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Auction, AuctionHistory, AuctionHistoryItem } from '../../models/auction.model';
import { Team, teamIdsByName } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';
import { PagerComponent } from '../shared/pager.component';
import { SquadChangesComponent } from './squad-changes.component';

@Component({
  selector: 'app-history',
  imports: [DatePipe, RouterLink, MoneyPipe, CrestComponent, PagerComponent, SquadChangesComponent],
  templateUrl: './history.component.html',
  styleUrl: './history.component.css',
})
export class HistoryComponent {
  private readonly auctionService = inject(AuctionService);

  /** From the address (?tab=direct), so reloading and the back button keep the tab. */
  readonly tab = input<string>();

  protected readonly history = signal<AuctionHistory | null>(null);
  protected readonly openAuction = signal<Auction | null>(null);
  protected readonly error = signal('');

  private readonly teams = signal<Team[]>([]);
  protected readonly teamIds = computed(() => teamIdsByName(this.teams()));

  constructor() {
    this.load(0);
    inject(AdminService)
      .getTeams()
      .subscribe({
        next: (teams) => this.teams.set(teams),
        // Only the shield colours depend on this.
        error: () => undefined,
      });
  }

  protected teamId(name: string): number | undefined {
    return this.teamIds().get(name);
  }

  protected load(page: number): void {
    this.openAuction.set(null);
    this.auctionService.getHistory(page).subscribe({
      next: (history) => this.history.set(history),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  protected toggleBids(item: AuctionHistoryItem): void {
    if (this.openAuction()?.id === item.id) {
      this.openAuction.set(null);
      return;
    }
    this.auctionService.getById(item.id).subscribe({
      next: (auction) => this.openAuction.set(auction),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
