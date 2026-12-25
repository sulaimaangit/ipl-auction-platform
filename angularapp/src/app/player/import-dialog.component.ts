import {
  Component,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Player } from '../../models/player.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { MoneyPipe } from '../shared/money';
import { NoticeService } from '../shared/notice.service';
import { PlayerFile, readPlayerFile } from './player-file';

/** Adds many players at once, after showing what was found in the file. */
@Component({
  selector: 'app-import-dialog',
  imports: [FormsModule, MoneyPipe],
  templateUrl: './import-dialog.component.html',
  styles: `
    .message ul {
      margin: 0.5rem 0 0;
      padding-left: 1.2rem;
    }

    .preview {
      max-height: 16rem;
      margin: 0;
      padding: 0;
      overflow-y: auto;
      border-block: 1px solid var(--line);
      list-style: none;
    }

    .preview li {
      display: flex;
      gap: 1rem;
      align-items: center;
      justify-content: space-between;
      padding: 0.45rem 0.5rem 0.45rem 0;
    }

    small {
      display: block;
      color: var(--muted);
      font-size: 0.875rem;
    }
  `,
})
export class ImportDialogComponent {
  private readonly adminService = inject(AdminService);
  private readonly notice = inject(NoticeService);

  readonly players = input.required<Player[]>();
  readonly changed = output();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly fileInput = viewChild.required<ElementRef<HTMLInputElement>>('fileInput');

  /** How many problems or skipped names are listed. */
  protected readonly shown = 8;
  protected readonly file = signal<PlayerFile | null>(null);
  protected readonly count = computed(() => {
    const file = this.file();
    return file && !file.problems.length ? file.players.length : 0;
  });
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  open(): void {
    this.clear(this.fileInput().nativeElement);
    this.dialog().nativeElement.showModal();
  }

  /** Also on every click: browsers do not report choosing the same, corrected file again. */
  protected clear(input: HTMLInputElement): void {
    input.value = '';
    this.file.set(null);
    this.error.set('');
  }

  protected async read(input: HTMLInputElement): Promise<void> {
    const chosen = input.files?.[0];
    if (!chosen) {
      return;
    }
    try {
      this.file.set(await readPlayerFile(chosen, this.players()));
    } catch {
      this.error.set('This file could not be read. Close it in other programs and try again.');
    }
  }

  protected save(): void {
    const count = this.count();
    if (!count || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.adminService.importPlayers(this.file()!.players).subscribe({
      next: () => {
        this.busy.set(false);
        this.dialog().nativeElement.close();
        this.notice.show(count === 1 ? '1 player added' : `${count} players added`);
        this.changed.emit();
      },
      error: (error) => {
        this.busy.set(false);
        this.error.set(errorMessage(error));
      },
    });
  }
}
