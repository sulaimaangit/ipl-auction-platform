import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { Auction, AuctionHistory, AuctionHistoryItem } from '../../models/auction.model';
import { errorMessage } from '../api';
import { AuctionService } from '../services/auction.service';

@Component({
  selector: 'app-history',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './history.component.html',
})
export class HistoryComponent {
  private readonly auctionService = inject(AuctionService);

  protected readonly history = signal<AuctionHistory | null>(null);
  protected readonly openAuction = signal<Auction | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.load(0);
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
