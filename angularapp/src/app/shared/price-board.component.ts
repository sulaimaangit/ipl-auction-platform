import { Component, computed, input } from '@angular/core';

import { formatMoney } from './money';

/** A price on number plates, like a hand-operated scoreboard. Only the plates that change flip over. */
@Component({
  selector: 'app-price-board',
  template: `
    <span class="sr-only">{{ text() }}</span>
    <span class="plates" aria-hidden="true" [style.--width]="width()">
      @for (character of characters(); track $index + character) {
        <span [class]="isDigit(character) ? 'plate' : 'mark'">{{ character }}</span>
      }
    </span>
  `,
  styles: `
    :host {
      display: block;
      container-type: inline-size;
    }

    .plates {
      display: flex;
      gap: 0.06em;
      align-items: flex-end;
      /* As large as fits: long prices get smaller plates instead of overflowing. */
      font-size: min(var(--plate-size, 5.75rem), calc(100cqi / var(--width)));
      font-stretch: 75%;
      font-weight: 750;
      line-height: 1;
    }

    .plate {
      display: grid;
      place-items: center;
      width: 0.68em;
      height: 1.14em;
      border-radius: 0.06em;
      background: linear-gradient(#071c14 49.2%, #000 49.2% 50.8%, #0a2219 50.8%);
      box-shadow: inset 0 0 0 1px var(--board-line);
      color: #fff;
      animation: flip 260ms ease-out;
    }

    .mark {
      width: 0.28em;
      padding-bottom: 0.08em;
      color: var(--on-board-muted);
    }

    .mark:first-child {
      width: 0.62em;
    }

    @keyframes flip {
      from {
        transform: rotateX(-90deg);
      }
    }
  `,
})
export class PriceBoardComponent {
  readonly amount = input.required<number>();

  protected readonly text = computed(() => formatMoney(this.amount()));
  protected readonly characters = computed(() => [...this.text()]);

  /** How many times wider than the font size the whole row is. */
  protected readonly width = computed(() =>
    this.characters().reduce(
      (total, character) => total + (this.isDigit(character) ? 0.75 : 0.35),
      0.4,
    ),
  );

  protected isDigit(character: string): boolean {
    return character >= '0' && character <= '9';
  }
}
