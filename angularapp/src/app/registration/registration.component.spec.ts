import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AuthService } from '../services/auth.service';
import { RegistrationComponent } from './registration.component';

describe('RegistrationComponent', () => {
  let fixture: ComponentFixture<RegistrationComponent>;
  const register = vi.fn();

  beforeEach(async () => {
    register.mockReset().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { register } }],
    });
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(RegistrationComponent);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;
  const submit = () => page().querySelector<HTMLButtonElement>('button[type=submit]')!;

  async function fill(values: Record<string, string>): Promise<void> {
    for (const [id, value] of Object.entries(values)) {
      const input = page().querySelector<HTMLInputElement>(`#${id}`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    await fixture.whenStable();
  }

  it('registers with valid details', async () => {
    await fill({ username: 'virat', password: 'Test@1234', confirmPassword: 'Test@1234' });
    submit().click();
    expect(register).toHaveBeenCalledWith('virat', 'Test@1234');
  });

  it.each([
    [{ username: 'v', password: 'Test@1234', confirmPassword: 'Test@1234' }, 'Username must be'],
    [{ username: 'virat', password: 'Test@1234', confirmPassword: 'Test@123' }, 'do not match'],
  ])('explains what is wrong with %o', async (values, message) => {
    await fill(values);
    expect(page().textContent).toContain(message);
    expect(submit().disabled).toBe(true);
  });

  it('shows which password rules are still missing', async () => {
    await fill({ username: 'virat', password: 'password1', confirmPassword: 'password1' });
    const missing = [...page().querySelectorAll('li:not(.met)')].map((rule) => rule.textContent);
    expect(missing).toHaveLength(2);
    expect(missing[0]).toContain('an uppercase letter');
    expect(missing[1]).toContain('a special character');
    expect(submit().disabled).toBe(true);
  });

  it('shows when the username is taken', async () => {
    register.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { detail: 'That username is taken.' } }),
      ),
    );
    await fill({ username: 'virat', password: 'Test@1234', confirmPassword: 'Test@1234' });
    submit().click();
    await fixture.whenStable();
    expect(page().textContent).toContain('That username is taken.');
    expect(submit().disabled).toBe(false);
  });
});
