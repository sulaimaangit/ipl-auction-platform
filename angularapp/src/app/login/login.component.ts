import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { errorMessage } from '../api';
import { AuthService } from '../services/auth.service';
import { EntranceComponent } from '../shared/entrance.component';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink, EntranceComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css',
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly passwordInput =
    viewChild.required<ElementRef<HTMLInputElement>>('passwordInput');

  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly showPassword = signal(false);
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  protected login(): void {
    // The button is not disabled for this: it would look broken when the browser fills in the fields.
    if (!this.username() || !this.password()) {
      this.error.set('Enter your username and password.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.username(), this.password()).subscribe({
      next: () => void this.router.navigate(['/auction']),
      error: (error) => {
        this.error.set(errorMessage(error));
        this.busy.set(false);
        this.passwordInput().nativeElement.select();
      },
    });
  }
}
