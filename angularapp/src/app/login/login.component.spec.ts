import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AuthService } from '../services/auth.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  const login = vi.fn();

  beforeEach(async () => {
    login.mockReset().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { login } }],
    });
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(LoginComponent);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;
  const field = (id: string) => page().querySelector<HTMLInputElement>(`#${id}`)!;

  async function submit(username: string, password: string): Promise<void> {
    for (const [id, value] of Object.entries({ username, password })) {
      field(id).value = value;
      field(id).dispatchEvent(new Event('input'));
    }
    await fixture.whenStable();
    page().querySelector<HTMLButtonElement>('[type=submit]')!.click();
    await fixture.whenStable();
  }

  it('goes to the auction after logging in', async () => {
    await submit('virat', 'Test@1234');
    expect(login).toHaveBeenCalledWith('virat', 'Test@1234');
    expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/auction']);
  });

  it('asks for what is missing', async () => {
    await submit('virat', '');
    expect(login).not.toHaveBeenCalled();
    expect(page().textContent).toContain('Enter your username and password.');
  });

  it('lets the user try again after a wrong password', async () => {
    const error = { detail: 'Invalid username or password.' };
    login.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 401, error })));
    await submit('virat', 'wrong');
    expect(page().textContent).toContain(error.detail);
    expect(field('username').value).toBe('virat');
    expect(page().querySelector<HTMLButtonElement>('[type=submit]')!.disabled).toBe(false);
  });

  it('can show the password', async () => {
    expect(field('password').type).toBe('password');
    page().querySelector<HTMLButtonElement>('.password button')!.click();
    await fixture.whenStable();
    expect(field('password').type).toBe('text');
  });
});
