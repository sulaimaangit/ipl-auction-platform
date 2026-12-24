import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { errorMessage } from '../api';
import { AuthService } from '../services/auth.service';

/** The same rule the backend enforces. */
const COMPLEX_PASSWORD = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,72}$/s;

@Component({
  selector: 'app-registration',
  imports: [FormsModule, RouterLink],
  templateUrl: './registration.component.html',
})
export class RegistrationComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly confirmPassword = signal('');
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  protected readonly passwordIsComplex = computed(() => COMPLEX_PASSWORD.test(this.password()));
  protected readonly passwordsMatch = computed(() => this.password() === this.confirmPassword());

  protected register(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.register(this.username(), this.password()).subscribe({
      next: () => void this.router.navigate(['/home']),
      error: (error) => {
        this.error.set(errorMessage(error));
        this.busy.set(false);
      },
    });
  }
}
