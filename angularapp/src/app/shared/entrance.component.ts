import { Component } from '@angular/core';

import { ExampleAuctionComponent } from './example-auction.component';

/** The page around the log in and create account forms: a floodlit board next to the form. */
@Component({
  selector: 'app-entrance',
  imports: [ExampleAuctionComponent],
  template: `
    <main>
      <div class="board floodlit"><app-example-auction /></div>
      <div class="side">
        <div class="form"><ng-content /></div>
      </div>
    </main>
  `,
  styles: `
    main {
      display: grid;
      grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
      /* Fills the window below the menu. */
      min-height: calc(100dvh - 4.1rem);
    }

    .board {
      display: grid;
      place-items: center;
      padding: 2.5rem 3rem;
    }

    .side {
      display: grid;
      place-items: center;
      padding: 2.5rem 1.5rem;
    }

    .form {
      display: grid;
      gap: 1.5rem;
      width: 100%;
      max-width: 24rem;
      animation: rise 500ms cubic-bezier(0.2, 0.8, 0.2, 1);
    }

    @keyframes rise {
      from {
        opacity: 0;
        transform: translateY(1.5rem);
      }
    }

    @media (max-width: 860px) {
      main {
        grid-template-columns: minmax(0, 1fr);
        grid-template-rows: auto 1fr;
      }

      .board {
        padding: 1rem 1rem 1.5rem;
      }

      .side {
        place-items: start center;
        padding: 1.75rem 1rem 3rem;
      }
    }
  `,
})
export class EntranceComponent {}
