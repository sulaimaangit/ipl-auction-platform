import { Component, computed, input } from '@angular/core';

/** Dark enough for white letters, and easy to tell apart. */
const COLOURS = [
  '#b3262e',
  '#1f5fae',
  '#a34a00',
  '#7a3fa0',
  '#0b6f82',
  '#9c2a6b',
  '#55640f',
  '#3b4ba3',
  '#7a4b2a',
  '#1e6f50',
];

/** A team's shield: always the same colour for the same team, so it can be recognised at a glance. */
@Component({
  selector: 'app-crest',
  template: `<span aria-hidden="true" [style.background]="colour()">{{ initials() }}</span>`,
  styles: `
    :host {
      display: inline-block;
      flex: none;
      font-size: 0.75rem;
    }

    :host(.large) {
      font-size: 1.6rem;
    }

    span {
      display: grid;
      place-items: center;
      width: 2.9em;
      height: 3.2em;
      padding-bottom: 0.45em;
      clip-path: polygon(0 0, 100% 0, 100% 68%, 50% 100%, 0 68%);
      color: #fff;
      font-stretch: 72%;
      font-weight: 750;
      line-height: 1;
    }
  `,
})
export class CrestComponent {
  readonly name = input.required<string>();
  /** Without an id the shield is grey. */
  readonly teamId = input<number | null>();

  protected readonly colour = computed(() => {
    const id = this.teamId();
    return id ? COLOURS[id % COLOURS.length] : '#53635a';
  });

  /** "Royal Challengers" becomes RC; a short name such as "RCB" stays whole. */
  protected readonly initials = computed(() => {
    const words = this.name().trim().split(/\s+/);
    const letters = words.length > 1 ? words.map((word) => word[0]).join('') : words[0].slice(0, 4);
    return letters.slice(0, 4).toUpperCase();
  });
}
