import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { User } from '../../models/user.model';
import { AuthService } from '../services/auth.service';
import { ProfileComponent } from './profile.component';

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

describe('ProfileComponent', () => {
  let fixture: ComponentFixture<ProfileComponent>;
  const user = signal<User | null>(ASHA);
  const updateProfile = vi.fn();
  const changePassword = vi.fn();

  beforeEach(async () => {
    user.set(ASHA);
    updateProfile.mockReset().mockReturnValue(of(ASHA));
    changePassword.mockReset().mockReturnValue(of(undefined));
    TestBed.configureTestingModule({
      providers: [{ provide: AuthService, useValue: { user, updateProfile, changePassword } }],
    });
    fixture = TestBed.createComponent(ProfileComponent);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;
  const field = (name: string) => page().querySelector<HTMLInputElement>(`[name=${name}]`)!;

  async function fill(values: Record<string, string>): Promise<void> {
    for (const [name, value] of Object.entries(values)) {
      field(name).value = value;
      field(name).dispatchEvent(new Event('input'));
      field(name).dispatchEvent(new Event('blur'));
    }
    await fixture.whenStable();
  }

  async function click(label: string): Promise<void> {
    [...page().querySelectorAll('button')].find((b) => b.textContent.trim() === label)!.click();
    await fixture.whenStable();
  }

  it('saves the new details', async () => {
    expect(page().textContent).toContain('Bidder for RCB');
    await fill({ fullName: 'Asha R', phone: '+91 98765 43210' });
    await click('Save details');
    expect(updateProfile).toHaveBeenCalledWith({
      username: 'asha',
      fullName: 'Asha R',
      email: '',
      phone: '+91 98765 43210',
    });
  });

  it.each([
    [{ username: 'a b' }, 'Username must be'],
    [{ email: 'asha' }, 'Enter an email address'],
    [{ phone: 'call me' }, 'A phone number has'],
  ])('does not save %o', async (values, message) => {
    await fill(values);
    await click('Save details');
    expect(page().textContent).toContain(message);
    expect(updateProfile).not.toHaveBeenCalled();
  });

  it('keeps what is being typed when the user is reloaded', async () => {
    await fill({ fullName: 'Asha R' });
    user.set({ ...ASHA });
    await fixture.whenStable();
    expect(field('fullName').value).toBe('Asha R');
  });

  it('changes the password, then empties the fields', async () => {
    await fill({
      currentPassword: 'Test@1234',
      password: 'New@12345',
      confirmPassword: 'New@12345',
    });
    await click('Change password');
    expect(changePassword).toHaveBeenCalledWith('Test@1234', 'New@12345');
    expect(field('currentPassword').value).toBe('');
    expect(field('password').value).toBe('');
  });

  it('says when the current password is wrong', async () => {
    const error = { detail: 'Your current password is not correct.' };
    changePassword.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 400, error })));
    await fill({ currentPassword: 'x', password: 'New@12345', confirmPassword: 'New@12345' });
    await click('Change password');
    expect(page().textContent).toContain(error.detail);
    expect(field('password').value).toBe('New@12345');
  });
});
