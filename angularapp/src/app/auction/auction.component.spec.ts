import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

import { Auction, CurrentAuction } from '../../models/auction.model';
import { Team } from '../../models/team.model';
import { Role, User } from '../../models/user.model';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { AuthService } from '../services/auth.service';
import { AuctionComponent } from './auction.component';

const RCB: Team = {
  id: 1,
  name: 'RCB',
  maximumBudget: 5000,
  spent: 0,
  remainingBudget: 5000,
  playerCount: 0,
  overseasCount: 0,
};

const LIVE: Auction = {
  id: 10,
  status: 'LIVE',
  player: {
    id: 5,
    name: 'Virat',
    age: 32,
    category: 'Batsman',
    biddingPrice: 1000,
    overseas: false,
    sold: false,
    soldPrice: null,
    teamId: null,
    teamName: null,
  },
  startingPrice: 1000,
  currentPrice: null,
  highestTeamId: null,
  highestTeamName: null,
  minimumNextBid: 1000,
  startedAt: '2030-01-01T00:00:00Z',
  endsAt: '2030-01-01T00:01:00Z',
  closedAt: null,
  bids: [],
};

describe('AuctionComponent', () => {
  let updates: Subject<CurrentAuction | null>;
  let fixture: ComponentFixture<AuctionComponent>;
  const getTeams = vi.fn();
  const auctionService = { watch: vi.fn(), placeBid: vi.fn(), start: vi.fn(), close: vi.fn() };

  function open(role: Role, teamId: number | null = null): void {
    const user: User = {
      id: 1,
      username: 'virat',
      fullName: null,
      email: null,
      phone: null,
      role,
      teamId,
      teamName: null,
      active: true,
    };
    updates = new Subject();
    auctionService.watch.mockReturnValue(updates);
    getTeams.mockReset().mockReturnValue(of([RCB]));
    auctionService.placeBid.mockReset().mockReturnValue(of(LIVE));
    TestBed.configureTestingModule({
      providers: [
        { provide: AuctionService, useValue: auctionService },
        {
          provide: AdminService,
          useValue: {
            getTeams,
            getPlayers: () => of([LIVE.player]),
            getSquadLimits: () => of({ maxPlayers: 25, maxOverseas: 8 }),
          },
        },
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { user: signal(user), hasRole: (...roles: Role[]) => roles.includes(role) },
        },
      ],
    });
    fixture = TestBed.createComponent(AuctionComponent);
  }

  async function receive(change: Partial<Auction> | null, serverTime = '2030-01-01T00:00:00Z') {
    updates.next({ auction: change && { ...LIVE, ...change }, serverTime });
    await fixture.whenStable();
  }

  const page = () => fixture.nativeElement as HTMLElement;
  const text = () => page().textContent;
  const button = (label: string) =>
    [...page().querySelectorAll('button')].find((candidate) =>
      candidate.textContent.trim().startsWith(label),
    );

  it('counts down by the server clock, not the computer clock', async () => {
    open('BIDDER', RCB.id);
    await receive({}, '2030-01-01T00:00:18Z');
    expect(text()).toContain('42s');
  });

  it('lets a bidder with a team bid the minimum', async () => {
    open('BIDDER', RCB.id);
    await receive({});
    expect(button('Bid ₹1,000')?.disabled).toBe(false);
    button('Bid')?.click();
    expect(auctionService.placeBid).toHaveBeenCalledWith(10, 1000);
    expect(button('Sell now')).toBeUndefined();
  });

  it('never raises the bid by itself when someone else bids', async () => {
    open('BIDDER', RCB.id);
    await receive({});
    await receive({
      currentPrice: 1000,
      highestTeamId: 2,
      highestTeamName: 'CSK',
      minimumNextBid: 1100,
    });

    // Pressing Enter in the amount field submits the form too.
    page().querySelector('form')!.dispatchEvent(new Event('submit'));
    expect(auctionService.placeBid).not.toHaveBeenCalled();
    expect(button('Bid')).toBeUndefined();

    button('Raise to ₹1,100')?.click();
    await fixture.whenStable();
    expect(auctionService.placeBid).not.toHaveBeenCalled();
    expect(button('Bid ₹1,100')?.disabled).toBe(false);
  });

  it('says who has outbid the team', async () => {
    open('BIDDER', RCB.id);
    await receive({
      currentPrice: 1100,
      highestTeamId: 2,
      highestTeamName: 'CSK',
      minimumNextBid: 1200,
      bids: [
        { teamName: 'CSK', amount: 1100, placedAt: LIVE.startedAt },
        { teamName: 'RCB', amount: 1000, placedAt: LIVE.startedAt },
      ],
    });
    expect(text()).toContain('CSK has outbid you.');
  });

  it('offers quick amounts, but only ones the team can afford', async () => {
    open('BIDDER', RCB.id);
    await receive({ startingPrice: 4000, minimumNextBid: 4000 });
    button('₹4,500')?.click();
    await fixture.whenStable();
    button('Bid ₹4,500')?.click();
    expect(auctionService.placeBid).toHaveBeenCalledWith(10, 4500);
    expect(button('₹6,000')?.disabled).toBe(true);
  });

  it('does not let a team outbid itself or its budget', async () => {
    open('BIDDER', RCB.id);
    await receive({ currentPrice: 1000, highestTeamId: RCB.id, highestTeamName: 'RCB' });
    expect(text()).toContain('Your team has the highest bid');
    expect(button('Bid')).toBeUndefined();

    await receive({ id: 11 });
    const amount = page().querySelector<HTMLInputElement>('[name=amount]')!;
    amount.value = '6000';
    amount.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(text()).toContain('more than your team has left');
    expect(button('Bid ₹6,000')?.disabled).toBe(true);

    await receive({ id: 12, minimumNextBid: 6000 });
    expect(text()).toContain('The next bid is ₹6,000. That is more than your team has left.');
    expect(button('Bid')).toBeUndefined();
  });

  it('uses a new budget straight away', async () => {
    open('BIDDER', RCB.id);
    getTeams.mockReturnValue(of([{ ...RCB, maximumBudget: 500, remainingBudget: 500 }]));
    await receive({});
    expect(button('Bid ₹1,000')).toBeUndefined();

    getTeams.mockReturnValue(of([RCB]));
    await receive({});
    expect(button('Bid ₹1,000')?.disabled).toBe(false);
  });

  it('fetches the budgets again after a lost connection, even when there are new bids', async () => {
    open('BIDDER', RCB.id);
    await receive({});
    updates.next(null);
    getTeams.mockClear();
    const firstBid = { teamName: 'CSK', amount: 1000, placedAt: LIVE.startedAt };
    await receive({ bids: [firstBid] });
    expect(getTeams).toHaveBeenCalledOnce();

    // An ordinary bid does not change any budget.
    await receive({ bids: [{ ...firstBid, amount: 1100 }, firstBid] });
    expect(getTeams).toHaveBeenCalledOnce();
  });

  it('does not offer a bid when the squad has no room for the player', async () => {
    open('BIDDER', RCB.id);
    getTeams.mockReturnValue(of([{ ...RCB, playerCount: 12, overseasCount: 8 }]));
    await receive({});
    expect(button('Bid ₹1,000')).toBeDefined();

    await receive({ id: 11, player: { ...LIVE.player, overseas: true } });
    expect(text()).toContain('already has 8 overseas players');
    expect(button('Bid')).toBeUndefined();

    getTeams.mockReturnValue(of([{ ...RCB, playerCount: 25 }]));
    await receive({ id: 12 });
    expect(text()).toContain('The squad is full');
    expect(button('Bid')).toBeUndefined();
  });

  it('tells bidders without a team what to do', async () => {
    open('BIDDER');
    await receive({});
    expect(text()).toContain('ask an admin');
    expect(button('Bid')).toBeUndefined();
  });

  it('shows why a bid was rejected', async () => {
    open('BIDDER', RCB.id);
    await receive({});
    auctionService.placeBid.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { detail: 'Bidding has closed.' } }),
      ),
    );
    button('Bid')?.click();
    await fixture.whenStable();
    expect(text()).toContain('Bidding has closed.');
  });

  it('lets staff run auctions but not bid', async () => {
    open('ORGANIZER');
    await receive(null);
    expect(button('Start auction')).toBeDefined();

    await receive({});
    expect(button('Close as unsold')).toBeDefined();
    expect(button('Start auction')).toBeUndefined();
    expect(button('Bid')).toBeUndefined();

    await receive({
      status: 'SOLD',
      currentPrice: 1500,
      highestTeamName: 'RCB',
      minimumNextBid: null,
    });
    expect(text()).toContain('Sold to RCB for ₹1,500');
    expect(button('Start auction')).toBeDefined();
  });

  it('says so when the connection drops', async () => {
    open('BIDDER');
    updates.next(null);
    await fixture.whenStable();
    expect(text()).toContain('Reconnecting');
    await receive(null);
    expect(text()).not.toContain('Reconnecting');
  });
});
