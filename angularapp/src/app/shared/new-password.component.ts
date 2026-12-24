import { Component, computed, model, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

/** The same rules the backend enforces. */
const RULES = [
  { text: '8 to 72 characters', pattern: /^.{8,72}$/s },
  { text: 'an uppercase letter', pattern: /[A-Z]/ },
  { text: 'a lowercase letter', pattern: /[a-z]/ },
  { text: 'a digit', pattern: /\d/ },
  { text: 'a special character, such as @ or !', pattern: /[^A-Za-z0-9]/ },
];

/** Asks for a new password twice, and shows which rules it still has to meet. */
@Component({
  selector: 'app-new-password',
  imports: [FormsModule],
  templateUrl: './new-password.component.html',
  styleUrl: './new-password.component.css',
})
export class NewPasswordComponent {
  readonly password = model('');
  protected readonly confirmPassword = signal('');

  protected readonly rules = computed(() =>
    RULES.map(({ text, pattern }) => ({ text, met: pattern.test(this.password()) })),
  );
  protected readonly matches = computed(() => this.password() === this.confirmPassword());
  readonly valid = computed(() => this.matches() && this.rules().every((rule) => rule.met));

  clear(): void {
    this.password.set('');
    this.confirmPassword.set('');
  }
}
