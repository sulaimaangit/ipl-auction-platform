import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { Player } from '../../models/player.model';
import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
import { PlayerComponent } from './player.component';

const VIRAT: Player = {
  id: 5,
  name: 'Virat',
  age: 32,
  category: 'Batsman',
  biddingPrice: 20_000_000,
  overseas: false,
  sold: false,
  soldPrice: null,
  teamId: null,
  teamName: null,
};

describe('PlayerComponent', () => {
  let fixture: ComponentFixture<PlayerComponent>;
  const savePlayer = vi.fn();

  beforeEach(async () => {
    // jsdom does not have these yet.
    HTMLDialogElement.prototype.showModal = vi.fn();
    HTMLDialogElement.prototype.close = vi.fn();
    savePlayer.mockReset().mockReturnValue(of(VIRAT));
    TestBed.configureTestingModule({
      providers: [
        { provide: AdminService, useValue: { savePlayer } },
        { provide: ConfirmService, useValue: { ask: vi.fn() } },
      ],
    });
    fixture = TestBed.createComponent(PlayerComponent);
    fixture.componentRef.setInput('players', [VIRAT]);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;
  const input = (name: string) => page().querySelector<HTMLInputElement>(`[name=${name}]`)!;

  async function click(label: string): Promise<void> {
    [...page().querySelectorAll('button')].find((b) => b.textContent.trim() === label)!.click();
    await fixture.whenStable();
  }

  it('takes the base price in lakh', async () => {
    await click('Edit');
    expect(input('playerLakh').value).toBe('200');
    input('playerLakh').value = '30.5';
    input('playerLakh').dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(page().textContent).toContain('That is ₹30,50,000.');

    await click('Save changes');
    expect(savePlayer).toHaveBeenCalledWith(5, {
      name: 'Virat',
      age: 32,
      category: 'Batsman',
      biddingPrice: 3_050_000,
      overseas: false,
    });
  });
});
