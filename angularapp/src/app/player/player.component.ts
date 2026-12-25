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
import { FormsModule, NgForm } from '@angular/forms';

import { CATEGORIES, Player, filterPlayers } from '../../models/player.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';
import { ConfirmService } from '../shared/confirm.service';
import { CrestComponent } from '../shared/crest.component';
import { LAKH, MoneyPipe } from '../shared/money';
import { NoticeService } from '../shared/notice.service';
import { ImportDialogComponent } from './import-dialog.component';

@Component({
  selector: 'app-player',
  imports: [FormsModule, MoneyPipe, CrestComponent, ImportDialogComponent],
  templateUrl: './player.component.html',
})
export class PlayerComponent {
  private readonly adminService = inject(AdminService);
  private readonly confirm = inject(ConfirmService);
  private readonly notice = inject(NoticeService);

  readonly players = input.required<Player[]>();
  readonly changed = output();

  private readonly form = viewChild.required(NgForm);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  protected readonly categories = CATEGORIES;

  protected readonly search = signal('');
  protected readonly show = signal<'all' | 'unsold' | 'sold'>('all');
  protected readonly shownPlayers = computed(() =>
    filterPlayers(this.players(), this.search()).filter(
      (player) => this.show() === 'all' || player.sold === (this.show() === 'sold'),
    ),
  );

  /** The player being edited, or null when the form creates a new one. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly name = signal('');
  protected readonly age = signal<number | null>(null);
  protected readonly category = signal('');
  /** Base prices are usually 20 lakh to 2 crore, so lakh is the easiest to type. */
  protected readonly lakh = signal<number | null>(null);
  protected readonly biddingPrice = computed(() => Math.round((this.lakh() ?? 0) * LAKH));
  protected readonly overseas = signal(false);
  protected readonly added = signal('');
  protected readonly formError = signal('');
  protected readonly error = signal('');

  protected add(): void {
    this.clearForm();
    this.dialog().nativeElement.showModal();
  }

  protected edit(player: Player): void {
    this.clearForm();
    this.editingId.set(player.id);
    this.name.set(player.name);
    this.age.set(player.age);
    this.category.set(player.category);
    this.lakh.set(player.biddingPrice / LAKH);
    this.overseas.set(player.overseas);
    this.dialog().nativeElement.showModal();
  }

  protected save(): void {
    const id = this.editingId();
    const name = this.name();
    const age = this.age();
    const biddingPrice = this.biddingPrice();
    if (age === null || !biddingPrice) {
      return;
    }
    const player = {
      name,
      age,
      category: this.category(),
      biddingPrice,
      overseas: this.overseas(),
    };
    this.adminService.savePlayer(id, player).subscribe({
      next: () => {
        this.clearForm();
        if (id === null) {
          // Stays open: players are usually added one after another.
          this.added.set(name);
        } else {
          this.dialog().nativeElement.close();
          this.notice.show(`${name} saved`);
        }
        this.changed.emit();
      },
      error: (error) => this.formError.set(errorMessage(error)),
    });
  }

  protected async delete(player: Player): Promise<void> {
    const goAhead = await this.confirm.ask({
      title: `Delete ${player.name}?`,
      detail: 'This cannot be undone.',
      action: 'Delete player',
    });
    if (!goAhead) {
      return;
    }
    this.error.set('');
    this.adminService.deletePlayer(player.id).subscribe({
      next: () => {
        this.notice.show(`${player.name} deleted`);
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  private clearForm(): void {
    this.editingId.set(null);
    this.name.set('');
    this.age.set(null);
    this.category.set('');
    this.lakh.set(null);
    this.overseas.set(false);
    this.added.set('');
    this.formError.set('');
    // Otherwise the emptied fields are marked as mistakes.
    this.form().control.markAsUntouched();
  }
}
