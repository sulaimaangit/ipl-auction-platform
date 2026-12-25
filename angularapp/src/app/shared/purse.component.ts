import { Component, booleanAttribute, computed, input } from '@angular/core';

import { Team } from '../../models/team.model';
import { MoneyPipe } from './money';

/** What a team has left to spend, as an amount and a bar. */
@Component({
  selector: 'app-purse',
  imports: [MoneyPipe],
  template: `
    <span class="number">
      <strong>{{ team().remainingBudget | money: 'short' }}</strong> left
      @if (!compact()) {
        of {{ team().maximumBudget | money: 'short' }}
      }
    </span>
    <span class="bar"><span [style.width.%]="percentLeft()"></span></span>
  `,
  styles: `
    :host {
      display: grid;
      gap: 0.3rem;
      min-width: 6.5rem;
    }

    .bar {
      height: 6px;
      overflow: hidden;
      border-radius: 3px;
      background: var(--line);
    }

    .bar span {
      display: block;
      height: 100%;
      border-radius: 3px;
      background: var(--green);
      transition: width 300ms;
    }
  `,
})
export class PurseComponent {
  readonly team = input.required<Team>();
  /** Leaves out the total, for narrow lists. */
  readonly compact = input(false, { transform: booleanAttribute });

  protected readonly percentLeft = computed(
    () => (this.team().remainingBudget / this.team().maximumBudget) * 100,
  );
}
