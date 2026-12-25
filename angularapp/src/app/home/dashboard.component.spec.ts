import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { Player } from '../../models/player.model';
import { User } from '../../models/user.model';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { DashboardComponent } from './dashboard.component';

const ASHA: User = {
  id: 7,
  username: 'asha',
  fullName: 'Asha Rao',
  email: null,
  phone: null,
  role: 'BIDDER',
  teamId: 1,
  teamName: 'RCB',
  active: true,
};
const RCB = {
  id: 1,
  name: 'RCB',
  maximumBudget: 400_000_000,
  spent: 90_000_000,
  remainingBudget: 310_000_000,
  playerCount: 2,
  overseasCount: 0,
};

function player(id: number, name: string, category: string, soldPrice: number | null): Player {
  const sold = soldPrice !== null;
  return {
    id,
    name,
    category,
    age: 30,
    biddingPrice: id * 1_000_000,
    overseas: false,
    sold,
    soldPrice,
    teamId: sold ? RCB.id : null,
    teamName: sold ? RCB.name : null,
  };
}

const PLAYERS = [
  player(1, 'Virat', 'Batsman', 30_000_000),
  player(2, 'Bumrah', 'Bowler', 60_000_000),
  player(3, 'Siraj', 'Bowler', null),
  player(4, 'Arshdeep', 'Bowler', null),
  player(5, 'Avesh', 'Bowler', null),
  player(6, 'Boult', 'Bowler', null),
];

describe('DashboardComponent', () => {
  async function open(auction: object | null): Promise<string> {
    const getCurrent = vi.fn(() => of({ auction, serverTime: '' }));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuctionService, useValue: { getCurrent } },
        {
          provide: AdminService,
          useValue: { getTeams: () => of([RCB]), getPlayers: () => of(PLAYERS) },
        },
      ],
    });
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.componentRef.setInput('user', ASHA);
    await vi.waitFor(() => expect(getCurrent).toHaveBeenCalled());
    await fixture.whenStable();
    return (fixture.nativeElement as HTMLElement).textContent.replace(/\s+/g, ' ');
  }

  it('sums up the auction so far', async () => {
    const text = await open(null);
    expect(text).toContain('Welcome to BidPavilion, Asha Rao');
    expect(text).toContain('The first auction has not started yet');
    expect(text).toContain('2 of 6');
    expect(text).toContain('₹9 crore');
    expect(text).toContain('Your team, 2 players');
    expect(text.indexOf('Bumrah')).toBeLessThan(text.indexOf('Virat'));
    expect(text).toContain('Boult, Avesh, Arshdeep and 1 more');
  });

  it('leads to the live auction', async () => {
    const text = await open({
      id: 1,
      status: 'LIVE',
      player: PLAYERS[2],
      startingPrice: 3_000_000,
      currentPrice: 4_000_000,
      highestTeamId: 1,
      highestTeamName: 'RCB',
    });
    expect(text).toContain('Live now');
    expect(text).toContain('₹40,00,000');
    expect(text).toContain('RCB has the highest bid');
    expect(text).toContain('Join the live auction');
  });
});
