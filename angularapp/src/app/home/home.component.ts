import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { displayName } from '../../models/user.model';
import { AuthService } from '../services/auth.service';
import { CrestComponent } from '../shared/crest.component';
import { PriceBoardComponent } from '../shared/price-board.component';

@Component({
  selector: 'app-home',
  imports: [RouterLink, CrestComponent, PriceBoardComponent],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent {
  protected readonly auth = inject(AuthService);
  protected readonly displayName = displayName;
}
