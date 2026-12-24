import { Component, ElementRef, effect, inject, viewChild } from '@angular/core';

import { ConfirmService } from './confirm.service';

@Component({
  selector: 'app-confirm',
  template: `
    <dialog #dialog aria-labelledby="confirm-title" (close)="confirm.answer(false)">
      @if (confirm.question(); as question) {
        <div class="stack">
          <h2 id="confirm-title">{{ question.title }}</h2>
          <p>{{ question.detail }}</p>
          <div class="dialog-actions">
            <button type="button" class="secondary" (click)="confirm.answer(false)">Go back</button>
            <button type="button" class="go-ahead" (click)="confirm.answer(true)">
              {{ question.action }}
            </button>
          </div>
        </div>
      }
    </dialog>
  `,
  styles: `
    .go-ahead,
    .go-ahead:hover:enabled {
      background: var(--red);
    }
  `,
})
export class ConfirmComponent {
  protected readonly confirm = inject(ConfirmService);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const dialog = this.dialog().nativeElement;
      if (this.confirm.question()) {
        dialog.showModal();
      } else if (dialog.open) {
        dialog.close();
      }
    });
  }
}
