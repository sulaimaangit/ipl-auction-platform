import { Injectable, signal } from '@angular/core';

const SHOWN_FOR_MS = 4000;

/** Briefly confirms that something worked. Problems stay on the page instead, next to what caused them. */
@Injectable({ providedIn: 'root' })
export class NoticeService {
  readonly text = signal('');
  private timer?: ReturnType<typeof setTimeout>;

  show(text: string): void {
    clearTimeout(this.timer);
    this.text.set(text);
    this.timer = setTimeout(() => this.text.set(''), SHOWN_FOR_MS);
  }
}
