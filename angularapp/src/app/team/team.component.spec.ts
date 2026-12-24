import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
import { TeamComponent } from './team.component';

const RCB = {
  id: 1,
  name: 'RCB',
  maximumBudget: 5000,
  spent: 1000,
  remainingBudget: 4000,
  playerCount: 1,
};

describe('TeamComponent', () => {
  let fixture: ComponentFixture<TeamComponent>;
  const adminService = { saveTeam: vi.fn(), deleteTeam: vi.fn() };
  const onChanged = vi.fn();
  const ask = vi.fn();

  beforeEach(async () => {
    // jsdom does not have these yet.
    HTMLDialogElement.prototype.showModal = vi.fn();
    HTMLDialogElement.prototype.close = vi.fn();
    adminService.saveTeam.mockReset().mockReturnValue(of(RCB));
    adminService.deleteTeam.mockReset().mockReturnValue(of(undefined));
    onChanged.mockReset();
    TestBed.configureTestingModule({
      providers: [
        { provide: AdminService, useValue: adminService },
        { provide: ConfirmService, useValue: { ask } },
      ],
    });
    fixture = TestBed.createComponent(TeamComponent);
    fixture.componentRef.setInput('teams', [RCB]);
    fixture.componentInstance.changed.subscribe(onChanged);
    await fixture.whenStable();
  });

  const page = () => fixture.nativeElement as HTMLElement;
  const input = (name: string) => page().querySelector<HTMLInputElement>(`[name=${name}]`)!;

  async function click(label: string): Promise<void> {
    [...page().querySelectorAll('button')].find((b) => b.textContent.trim() === label)!.click();
    await fixture.whenStable();
  }

  async function fill(name: string, value: string): Promise<void> {
    input(name).value = value;
    input(name).dispatchEvent(new Event('input'));
    input(name).dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  }

  async function submit(): Promise<void> {
    page().querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
  }

  it('adds a team, then offers a clean form', async () => {
    await click('Add team');
    await fill('teamName', 'CSK');
    await fill('maximumBudget', '3000');
    await submit();

    expect(adminService.saveTeam).toHaveBeenCalledWith(null, { name: 'CSK', maximumBudget: 3000 });
    expect(onChanged).toHaveBeenCalled();
    expect(input('teamName').value).toBe('');
    expect(input('teamName').classList).not.toContain('ng-touched');
  });

  it('edits an existing team', async () => {
    await click('Edit');
    expect(input('teamName').value).toBe('RCB');
    await fill('maximumBudget', '6000');
    await submit();
    expect(adminService.saveTeam).toHaveBeenCalledWith(1, { name: 'RCB', maximumBudget: 6000 });
  });

  it('deletes only after confirmation, and shows why it was refused', async () => {
    ask.mockResolvedValue(false);
    await click('Delete');
    expect(adminService.deleteTeam).not.toHaveBeenCalled();

    ask.mockResolvedValue(true);
    adminService.deleteTeam.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { detail: 'Release them first.' } }),
      ),
    );
    await click('Delete');
    expect(page().textContent).toContain('Release them first.');
    expect(onChanged).not.toHaveBeenCalled();
  });
});
