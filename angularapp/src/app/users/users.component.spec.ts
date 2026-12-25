import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { User } from '../../models/user.model';
import { AdminService } from '../services/admin.service';
import { AuthService } from '../services/auth.service';
import { ConfirmService } from '../shared/confirm.service';
import { UsersComponent } from './users.component';

const ASHA: User = {
  id: 7,
  username: 'asha',
  fullName: null,
  email: null,
  phone: null,
  role: 'BIDDER',
  teamId: null,
  teamName: null,
  active: true,
};
const RCB = {
  id: 1,
  name: 'RCB',
  maximumBudget: 5000,
  spent: 0,
  remainingBudget: 5000,
  playerCount: 0,
  overseasCount: 0,
};

describe('UsersComponent', () => {
  let fixture: ComponentFixture<UsersComponent>;
  const updateAccess = vi.fn();
  const updateUserDetails = vi.fn();
  const ask = vi.fn();
  const resetPassword = vi.fn();
  const setActive = vi.fn();
  const deleteUser = vi.fn();
  const onChanged = vi.fn();
  const loggedIn = signal<User>({ ...ASHA, id: 1, role: 'ADMIN' });

  beforeEach(async () => {
    // jsdom does not have these yet.
    HTMLDialogElement.prototype.showModal = vi.fn();
    HTMLDialogElement.prototype.close = vi.fn();
    updateUserDetails.mockReset().mockReturnValue(of({ ...ASHA, fullName: 'Asha Rao' }));
    updateAccess.mockReset().mockReturnValue(of(ASHA));
    resetPassword.mockReset().mockReturnValue(of(undefined));
    setActive.mockReset().mockReturnValue(of(ASHA));
    deleteUser.mockReset().mockReturnValue(of(undefined));
    onChanged.mockReset();
    loggedIn.set({ ...ASHA, id: 1, role: 'ADMIN' });
    ask.mockReset().mockResolvedValue(true);
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AdminService,
          useValue: { updateAccess, updateUserDetails, resetPassword, setActive, deleteUser },
        },
        { provide: AuthService, useValue: { user: loggedIn } },
        { provide: ConfirmService, useValue: { ask } },
      ],
    });
    fixture = TestBed.createComponent(UsersComponent);
    fixture.componentRef.setInput('users', [ASHA]);
    fixture.componentRef.setInput('teams', [RCB]);
    fixture.componentInstance.changed.subscribe(onChanged);
    await fixture.whenStable();
  });

  const select = (label: string) =>
    (fixture.nativeElement as HTMLElement).querySelector<HTMLSelectElement>(
      `[aria-label="${label} of asha"]`,
    )!;

  async function choose(label: string, value: string): Promise<void> {
    select(label).value = value;
    select(label).dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  it('gives a bidder a team straight away', async () => {
    await choose('Team', '1');
    expect(updateAccess).toHaveBeenCalledWith(7, 'BIDDER', 1);
    expect(ask).not.toHaveBeenCalled();
  });

  it('asks before changing a role, and puts it back when the answer is no', async () => {
    ask.mockResolvedValue(false);
    await choose('Role', 'ADMIN');
    expect(updateAccess).not.toHaveBeenCalled();
    expect(select('Role').value).toBe('BIDDER');

    ask.mockResolvedValue(true);
    await choose('Role', 'ORGANIZER');
    expect(updateAccess).toHaveBeenCalledWith(7, 'ORGANIZER', null);
  });

  it("edits a user's name and contact details", async () => {
    const page = fixture.nativeElement as HTMLElement;
    page.querySelector<HTMLButtonElement>('[aria-label="Edit details of asha"]')!.click();
    await fixture.whenStable();
    const name = page.querySelector<HTMLInputElement>('[name=fullName]')!;
    name.value = 'Asha Rao';
    name.dispatchEvent(new Event('input'));
    page.querySelector<HTMLButtonElement>('dialog [type=submit]')!.click();
    expect(updateUserDetails).toHaveBeenCalledWith(7, {
      username: 'asha',
      fullName: 'Asha Rao',
      email: '',
      phone: '',
    });
  });

  describe('account controls', () => {
    const page = () => fixture.nativeElement as HTMLElement;

    async function click(label: string): Promise<void> {
      [...page().querySelectorAll('button')].find((b) => b.textContent.trim() === label)!.click();
      await fixture.whenStable();
    }

    it('sets a new password', async () => {
      await click('Edit');
      await click('Set a new password');
      for (const name of ['password', 'confirmPassword']) {
        const field = page().querySelector<HTMLInputElement>(`[name=${name}]`)!;
        field.value = 'New@12345';
        field.dispatchEvent(new Event('input'));
      }
      await fixture.whenStable();
      await click('Set new password');
      expect(resetPassword).toHaveBeenCalledWith(7, 'New@12345');
      expect(onChanged).toHaveBeenCalled();
    });

    it('disables only after confirmation, and enables straight away', async () => {
      ask.mockResolvedValue(false);
      await click('Edit');
      await click('Disable account');
      expect(setActive).not.toHaveBeenCalled();
      ask.mockResolvedValue(true);
      await click('Disable account');
      expect(setActive).toHaveBeenCalledWith(7, false);

      fixture.componentRef.setInput('users', [{ ...ASHA, active: false }]);
      await fixture.whenStable();
      expect(page().textContent).toContain('Disabled');
      expect(page().textContent).not.toContain('no team yet');
      ask.mockClear();
      await click('Edit');
      await click('Enable account');
      expect(setActive).toHaveBeenCalledWith(7, true);
      expect(ask).not.toHaveBeenCalled();
    });

    it('explains why a user cannot be deleted', async () => {
      const error = { detail: 'asha has placed bids.' };
      deleteUser.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409, error })));
      await click('Edit');
      await click('Delete account');
      expect(deleteUser).toHaveBeenCalledWith(7);
      expect(page().textContent).toContain(error.detail);
      expect(onChanged).not.toHaveBeenCalled();
    });

    it('are not offered for your own account', async () => {
      loggedIn.set(ASHA);
      await click('Edit');
      expect(page().textContent).not.toContain('Delete account');
    });
  });

  it('puts the choice back and explains when the server refuses', async () => {
    updateAccess.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 404, error: { detail: 'Team not found.' } }),
      ),
    );
    await choose('Team', '1');
    expect(select('Team').value).toBe('');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Team not found.');
  });
});
