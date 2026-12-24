import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { displayName } from '../../models/user.model';
import { AuthService } from '../services/auth.service';
import { CrestComponent } from '../shared/crest.component';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive, CrestComponent],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.css',
})
export class NavbarComponent {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly displayName = displayName;

  protected logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}
