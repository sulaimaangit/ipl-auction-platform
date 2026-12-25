import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { errorMessage } from '../api';
import { AuthService } from '../services/auth.service';
import { EntranceComponent } from '../shared/entrance.component';
import { NewPasswordComponent } from '../shared/new-password.component';

@Component({
  selector: 'app-registration',
  imports: [FormsModule, RouterLink, EntranceComponent, NewPasswordComponent],
  templateUrl: './registration.component.html',
})
export class RegistrationComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly error = signal('');
  protected readonly busy = signal(false);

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
