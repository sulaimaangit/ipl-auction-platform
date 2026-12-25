import { Component, input, output } from '@angular/core';

/** Goes through a list that is newest first; hidden when it fits on one page. */
@Component({
  selector: 'app-pager',
  template: `
    @if (totalPages() > 1) {
      <div class="row">
        <button
          type="button"
          class="secondary small"
          [disabled]="page() === 0"
          (click)="open.emit(page() - 1)"
        >
          Newer
        </button>
        <span>Page {{ page() + 1 }} of {{ totalPages() }}</span>
        <button
          type="button"
          class="secondary small"
          [disabled]="page() + 1 >= totalPages()"
          (click)="open.emit(page() + 1)"
        >
          Older
        </button>
      </div>
    }
  `,
  styles: `
    .row {
      margin-top: 1rem;
    }
  `,
})
export class PagerComponent {
  /** The first page is 0. */
  readonly page = input.required<number>();
  readonly totalPages = input.required<number>();
  readonly open = output<number>();
}
