import { Component, inject } from '@angular/core';

import { AuthService } from '../services/auth.service';
import { DashboardComponent } from './dashboard.component';
import { LandingComponent } from './landing.component';

@Component({
  selector: 'app-home',
  imports: [DashboardComponent, LandingComponent],
  template: `
    @if (auth.user(); as user) {
      <app-dashboard [user]="user" />
    } @else {
      <app-landing />
    }
  `,
})
export class HomeComponent {
  protected readonly auth = inject(AuthService);
}
