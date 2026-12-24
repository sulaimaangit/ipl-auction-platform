import { Component, inject } from '@angular/core';

import { NoticeService } from './notice.service';

@Component({
  selector: 'app-notice',
  template: `
    <div role="status">
      @if (notice.text(); as text) {
        <p>{{ text }}</p>
      }
    </div>
  `,
  styles: `
    div {
      position: fixed;
      inset: auto 1rem 1.25rem;
      z-index: 10;
      display: grid;
      justify-items: center;
      pointer-events: none;
    }

    p {
      padding: 0.75rem 1.1rem;
      border-radius: 6px;
      background: var(--board);
      color: var(--on-board);
      font-weight: 600;
      box-shadow: 0 8px 28px rgb(8 28 20 / 35%);
      animation: rise 180ms ease-out;
    }

    @keyframes rise {
      from {
        opacity: 0;
        transform: translateY(0.75rem);
      }
    }
  `,
})
export class NoticeComponent {
  protected readonly notice = inject(NoticeService);
}
