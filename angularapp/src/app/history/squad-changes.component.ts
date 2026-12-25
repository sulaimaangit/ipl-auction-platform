import { DatePipe } from '@angular/common';
import { Component, inject, input, signal } from '@angular/core';

import { SquadChanges } from '../../models/auction.model';
import { errorMessage } from '../api';
import { AuctionService } from '../services/auction.service';
import { CrestComponent } from '../shared/crest.component';
import { MoneyPipe } from '../shared/money';
import { PagerComponent } from '../shared/pager.component';

/** The part of the history that did not go through an auction. */
@Component({
  selector: 'app-squad-changes',
  imports: [DatePipe, MoneyPipe, CrestComponent, PagerComponent],
  template: `
    <section class="panel">
      @if (error()) {
        <p class="message bad" role="alert">{{ error() }}</p>
      }
      @if (changes(); as changes) {
        @if (changes.items.length) {
          <div class="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Player</th>
                  <th>What happened</th>
                  <th class="number">Price</th>
                  <th class="wide">When</th>
                </tr>
              </thead>
              <tbody>
                @for (change of changes.items; track change.id) {
                  <tr>
                    <td>
                      <strong>{{ change.playerName }}</strong>
                      <small>{{ change.category }}</small>
                    </td>
                    <td>
                      <span class="with-crest">
                        <app-crest
                          [name]="change.teamName"
                          [teamId]="teamIds().get(change.teamName)"
                        />
                        {{ change.type === 'RELEASE' ? 'Released by' : 'Sold directly to' }}
                        {{ change.teamName }}
                      </span>
                    </td>
                    <td class="number">
                      {{ change.price | money }}
                      @if (change.type === 'RELEASE') {
                        <small>paid back</small>
                      }
                    </td>
                    <td class="wide">{{ change.happenedAt | date: 'd MMM y, h:mm a' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        } @else {
          <p class="empty">Nobody has been released or sold without an auction yet.</p>
        }
        <app-pager [page]="changes.page" [totalPages]="changes.totalPages" (open)="load($event)" />
      }
    </section>
  `,
  styles: `
    small {
      display: block;
      color: var(--muted);
      font-size: 0.875rem;
    }
  `,
})
export class SquadChangesComponent {
  private readonly auctionService = inject(AuctionService);

  /** Only for the shield colours. */
  readonly teamIds = input.required<Map<string, number>>();

  protected readonly changes = signal<SquadChanges | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.load(0);
  }

  protected load(page: number): void {
    this.error.set('');
    this.auctionService.getSquadChanges(page).subscribe({
      next: (changes) => this.changes.set(changes),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
