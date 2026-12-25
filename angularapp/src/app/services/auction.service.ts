import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';

import { Auction, AuctionHistory, CurrentAuction, SquadChanges } from '../../models/auction.model';
import { API_URL } from '../api';
import { AuthService } from './auth.service';

const RECONNECT_DELAY_MS = 2000;

@Injectable({ providedIn: 'root' })
export class AuctionService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  start(playerId: number): Observable<Auction> {
    return this.http.post<Auction>(`${API_URL}/auction`, { playerId });
  }

  placeBid(auctionId: number, amount: number): Observable<Auction> {
    return this.http.post<Auction>(`${API_URL}/auction/${auctionId}/bids`, { amount });
  }

  close(auctionId: number): Observable<Auction> {
    return this.http.post<Auction>(`${API_URL}/auction/${auctionId}/close`, null);
  }

  cancel(auctionId: number): Observable<Auction> {
    return this.http.post<Auction>(`${API_URL}/auction/${auctionId}/cancel`, null);
  }

  /** Once. For every change as it happens, use watch(). */
  getCurrent(): Observable<CurrentAuction> {
    return this.http.get<CurrentAuction>(`${API_URL}/auction/current`);
  }

  getById(auctionId: number): Observable<Auction> {
    return this.http.get<Auction>(`${API_URL}/auction/${auctionId}`);
  }

  getHistory(page: number): Observable<AuctionHistory> {
    return this.http.get<AuctionHistory>(`${API_URL}/auction/history`, { params: { page } });
  }

  /** Sales at the base price and releases. */
  getSquadChanges(page: number): Observable<SquadChanges> {
    return this.http.get<SquadChanges>(`${API_URL}/auction/squad-changes`, { params: { page } });
  }

  /**
   * The current auction now and after every change. Emits null when the connection drops,
   * then reconnects by itself until unsubscribed.
   */
  watch(): Observable<CurrentAuction | null> {
    return new Observable((subscriber) => {
      const stop = new AbortController();
      void (async () => {
        while (!stop.signal.aborted) {
          try {
            await this.readStream(stop.signal, (update) => subscriber.next(update));
          } catch {
            // Dropped connection or server restart: reconnect below.
          }
          if (!stop.signal.aborted) {
            subscriber.next(null);
            await new Promise((resolve) => setTimeout(resolve, RECONNECT_DELAY_MS));
          }
        }
      })();
      return () => stop.abort();
    });
  }

  /** The browser's own EventSource cannot send the login token, hence fetch. */
  private async readStream(
    signal: AbortSignal,
    onUpdate: (update: CurrentAuction) => void,
  ): Promise<void> {
    const response = await fetch(`${API_URL}/auction/stream`, {
      signal,
      headers: { Authorization: `Bearer ${this.auth.token()}` },
    });
    if (response.status === 401) {
      this.auth.logout();
      void this.router.navigate(['/login']);
      return;
    }
    if (!response.ok || !response.body) {
      throw new Error(`Auction stream failed with status ${response.status}`);
    }

    const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
    let unfinishedLine = '';
    for (;;) {
      const { done, value } = await reader.read();
      if (done) {
        return;
      }
      const lines = (unfinishedLine + value).split('\n');
      unfinishedLine = lines.pop() ?? '';
      for (const line of lines) {
        if (line.startsWith('data:')) {
          onUpdate(JSON.parse(line.slice('data:'.length)));
        }
      }
    }
  }
}
