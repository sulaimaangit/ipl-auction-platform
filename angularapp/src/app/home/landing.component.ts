import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Team } from '../../models/team.model';
import { CrestComponent } from '../shared/crest.component';
import { ExampleAuctionComponent } from '../shared/example-auction.component';
import { MoneyPipe } from '../shared/money';
import { PurseComponent } from '../shared/purse.component';

/** What visitors see before they log in. */
@Component({
  selector: 'app-landing',
  imports: [RouterLink, MoneyPipe, CrestComponent, PurseComponent, ExampleAuctionComponent],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.css',
})
export class LandingComponent {
  protected readonly exampleTeam: Team = {
    id: 1,
    name: 'Harbour Hawks',
    maximumBudget: 400_000_000,
    spent: 125_000_000,
    remainingBudget: 275_000_000,
    playerCount: 5,
    overseasCount: 1,
  };
  protected readonly exampleSquad = [
    { category: 'Batsman', players: 2 },
    { category: 'Bowler', players: 2 },
    { category: 'All-Rounder', players: 1 },
    { category: 'Wicket Keeper', players: 0 },
  ];
  protected readonly exampleLots = [
    { player: 'Fast bowler', price: 20_000_000 },
    { player: 'Opening batter', price: 15_000_000 },
    { player: 'Wicket keeper', price: 10_000_000 },
  ];
}
