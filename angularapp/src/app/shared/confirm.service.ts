import { Injectable, signal } from '@angular/core';

export interface Question {
  title: string;
  detail: string;
  /** What the button that goes ahead says, such as "Delete team". */
  action: string;
}

/** Asks before something that is hard to undo. ConfirmComponent shows the question. */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  readonly question = signal<Question | null>(null);
  private resolve: (goAhead: boolean) => void = () => undefined;

  ask(question: Question): Promise<boolean> {
    this.answer(false);
    this.question.set(question);
    return new Promise((resolve) => (this.resolve = resolve));
  }

  answer(goAhead: boolean): void {
    this.question.set(null);
    this.resolve(goAhead);
  }
}
