import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';

import { Auction, AuctionHistory, AuctionHistoryItem } from '../../models/auction.model';
import { Team, teamIdsByName } from '../../models/team.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';

@Component({
  selector: 'app-history',
  imports: [DatePipe, MoneyPipe, CrestComponent],
  templateUrl: './history.component.html',
  styleUrl: './history.component.css',
})
export class HistoryComponent {
  private readonly auctionService = inject(AuctionService);

  protected readonly history = signal<AuctionHistory | null>(null);
  protected readonly openAuction = signal<Auction | null>(null);
  protected readonly error = signal('');

  private readonly teams = signal<Team[]>([]);
  private readonly teamIds = computed(() => teamIdsByName(this.teams()));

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
