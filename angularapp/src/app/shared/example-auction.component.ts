import { Component, computed, effect, signal } from '@angular/core';

import { CrestComponent } from './crest.component';
import { MoneyPipe } from './money';
import { PriceBoardComponent } from './price-board.component';

const HAWKS = { team: 'Harbour Hawks', teamId: 1 };
const RANGERS = { team: 'Hill Rangers', teamId: 2 };
const COMETS = { team: 'City Comets', teamId: 3 };

/** Made up, because real players and teams would look like real results. */
const LOTS = [
  {
    player: 'Fast bowler',
    basePrice: 20_000_000,
    bids: [
      { ...HAWKS, amount: 20_000_000 },
      { ...RANGERS, amount: 24_500_000 },
      { ...HAWKS, amount: 31_000_000 },
      { ...COMETS, amount: 38_500_000 },
    ],
  },
  {
    player: 'Opening batter',
    basePrice: 15_000_000,
    bids: [
      { ...COMETS, amount: 15_000_000 },
      { ...HAWKS, amount: 22_500_000 },
      { ...COMETS, amount: 40_000_000 },
      { ...RANGERS, amount: 56_500_000 },
    ],
  },
  {
    player: 'Wicket keeper',
    basePrice: 10_000_000,
    bids: [
      { ...RANGERS, amount: 10_000_000 },
      { ...COMETS, amount: 17_500_000 },
      { ...RANGERS, amount: 26_000_000 },
      { ...HAWKS, amount: 29_500_000 },
    ],
  },
];

const FRAME_MS = 1300;
const SOLD_FRAMES = 3;

/** Each lot: no bids yet, then one more bid per frame, then sold for a while. */
const FRAMES = LOTS.flatMap((lot) => [
  ...Array.from({ length: lot.bids.length + 1 }, (_, bids) => ({ lot, bids, sold: false })),
  ...Array.from({ length: SOLD_FRAMES }, () => ({ lot, bids: lot.bids.length, sold: true })),
]);

/** Plays short made-up auctions, over and over, to show what the site is about. */
@Component({
  selector: 'app-example-auction',
  imports: [PriceBoardComponent, CrestComponent, MoneyPipe],
  templateUrl: './example-auction.component.html',
  styleUrl: './example-auction.component.css',
})
export class ExampleAuctionComponent {
  /** People who prefer less motion see a still board, and can start it themselves. */
  protected readonly playing = signal(
    !window.matchMedia?.('(prefers-reduced-motion: reduce)').matches,
  );
  private readonly position = signal(this.playing() ? 0 : 3);

  protected readonly frame = computed(() => FRAMES[this.position()]);
  /** The newest first. */
  protected readonly bids = computed(() =>
    this.frame().lot.bids.slice(0, this.frame().bids).reverse(),
  );
  protected readonly price = computed(() => this.bids()[0]?.amount ?? this.frame().lot.basePrice);

  constructor() {
    effect((onCleanup) => {
      if (this.playing()) {
        const timer = setInterval(
          () => this.position.update((position) => (position + 1) % FRAMES.length),
          FRAME_MS,
        );
        onCleanup(() => clearInterval(timer));
      }
    });
  }
}
