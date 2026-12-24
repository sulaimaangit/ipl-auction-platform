import { Component, OnInit, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { User, UserDetails } from '../../models/user.model';

/** The buttons go between the tags, so that a page and a dialog can each have their own. */
@Component({
  selector: 'app-user-details-form',
  imports: [FormsModule],
  template: `
    <form class="stack" #form="ngForm" (ngSubmit)="form.valid && submit()">
      <label>
        Username
        <input
          name="username"
          [(ngModel)]="username"
          #usernameField="ngModel"
          required
          pattern="[A-Za-z0-9._\\-]{3,50}"
          autocomplete="username"
          aria-describedby="username-hint"
        />
      </label>
      @if (usernameField.invalid) {
        <p class="message bad" id="username-hint">
          Username must be 3-50 letters, digits, dots, dashes or underscores.
        </p>
      } @else {
        <p class="hint" id="username-hint">This is the name used to log in.</p>
      }
      <label>
        Full name (optional)
        <input name="fullName" [(ngModel)]="fullName" maxlength="100" autocomplete="name" />
      </label>
      <label>
        Email (optional)
        <input
          name="email"
          type="email"
          [(ngModel)]="email"
          #emailField="ngModel"
          email
          maxlength="254"
          autocomplete="email"
        />
      </label>
      @if (emailField.invalid && emailField.touched) {
        <p class="message bad">Enter an email address such as name&#64;example.com.</p>
      }
      <label>
        Phone (optional)
        <input
          name="phone"
          type="tel"
          [(ngModel)]="phone"
          #phoneField="ngModel"
          pattern="\\+?[0-9 \\(\\)\\-]{6,20}"
          autocomplete="tel"
        />
      </label>
      @if (phoneField.invalid && phoneField.touched) {
        <p class="message bad">A phone number has 6 to 20 digits, and may start with +.</p>
      }
      @if (error()) {
        <p class="message bad" role="alert">{{ error() }}</p>
      }
      <ng-content />
    </form>
  `,
  styles: `
    .hint {
      margin-top: -0.6rem;
      color: var(--muted);
      font-size: 0.9375rem;
    }
  `,
})
export class UserDetailsFormComponent implements OnInit {
  readonly user = input.required<User>();
  readonly error = input('');
  readonly save = output<UserDetails>();

  protected readonly username = signal('');
  protected readonly fullName = signal('');
  protected readonly email = signal('');
  protected readonly phone = signal('');

  /** Copied only once: the user is reloaded now and then, which must not undo what is being typed. */
  ngOnInit(): void {
    const { username, fullName, email, phone } = this.user();
    this.username.set(username);
    this.fullName.set(fullName ?? '');
    this.email.set(email ?? '');
    this.phone.set(phone ?? '');
  }

  protected submit(): void {
    this.save.emit({
      username: this.username(),
      fullName: this.fullName(),
      email: this.email(),
      phone: this.phone(),
    });
  }
}
