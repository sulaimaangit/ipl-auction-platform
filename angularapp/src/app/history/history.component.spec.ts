import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { AuctionHistoryItem, SquadChange } from '../../models/auction.model';
import { AdminService } from '../services/admin.service';
import { AuctionService } from '../services/auction.service';
import { HistoryComponent } from './history.component';

const SOLD: AuctionHistoryItem = {
  id: 3,
  playerName: 'Virat',
  category: 'Batsman',
  status: 'SOLD',
  startingPrice: 20_000_000,
  finalPrice: 35_000_000,
  teamName: 'RCB',
  closedAt: '2030-01-01T00:00:00Z',
};
const RELEASE: SquadChange = {
  id: 8,
  type: 'RELEASE',
  playerName: 'Faf',
  category: 'Batsman',
  teamName: 'RCB',
  price: 9_000_000,
  happenedAt: '2030-01-01T00:00:00Z',
};

describe('HistoryComponent', () => {
  let fixture: ComponentFixture<HistoryComponent>;
  const getSquadChanges = vi.fn();

  beforeEach(async () => {
    getSquadChanges.mockReset().mockReturnValue(of({ items: [RELEASE], page: 0, totalPages: 2 }));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AdminService, useValue: { getTeams: () => of([]) } },
        {
          provide: AuctionService,
          useValue: {
            getHistory: () => of({ items: [SOLD], page: 0, totalPages: 1 }),
            getSquadChanges,
          },
        },
      ],
    });
    fixture = TestBed.createComponent(HistoryComponent);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;

  it('shows the auctions first', () => {
    expect(page().textContent).toContain('Virat');
    expect(page().textContent).toContain('₹3,50,00,000');
    expect(page().textContent).not.toContain('Older');
    expect(getSquadChanges).not.toHaveBeenCalled();
  });

  it('shows direct sales and releases on their own tab, page by page', async () => {
    fixture.componentRef.setInput('tab', 'direct');
    await fixture.whenStable();
    expect(page().textContent).toContain('Faf');
    expect(page().textContent).toMatch(/Released by\s+RCB/);
    expect(page().textContent).not.toContain('Virat');

    [...page().querySelectorAll('button')].find((b) => b.textContent.trim() === 'Older')!.click();
    expect(getSquadChanges).toHaveBeenLastCalledWith(1);
  });
});
