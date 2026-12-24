import { DecimalPipe } from '@angular/common';
import { Component, inject, input, output, signal, viewChild } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';

import { CATEGORIES, Player } from '../../models/player.model';
import { errorMessage } from '../api';
import { AdminService } from '../services/admin.service';

@Component({
  selector: 'app-player',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './player.component.html',
})
export class PlayerComponent {
  private readonly adminService = inject(AdminService);

  readonly players = input.required<Player[]>();
  readonly changed = output();

  private readonly form = viewChild.required(NgForm);

  protected readonly categories = CATEGORIES;

  /** The player being edited, or null when the form creates a new one. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly name = signal('');
  protected readonly age = signal<number | null>(null);
  protected readonly category = signal('');
  protected readonly biddingPrice = signal<number | null>(null);
  protected readonly error = signal('');

  protected edit(player: Player): void {
    this.editingId.set(player.id);
    this.name.set(player.name);
    this.age.set(player.age);
    this.category.set(player.category);
    this.biddingPrice.set(player.biddingPrice);
    this.error.set('');
  }

  protected clearForm(): void {
    this.editingId.set(null);
    this.name.set('');
    this.age.set(null);
    this.category.set('');
    this.biddingPrice.set(null);
    this.error.set('');
    // Otherwise the emptied fields are marked as mistakes.
    this.form().control.markAsUntouched();
  }

  protected save(): void {
    const age = this.age();
    const biddingPrice = this.biddingPrice();
    if (age === null || biddingPrice === null) {
      return;
    }
    const player = { name: this.name(), age, category: this.category(), biddingPrice };
    this.adminService.savePlayer(this.editingId(), player).subscribe({
      next: () => {
        this.clearForm();
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  protected delete(player: Player): void {
    if (!confirm(`Delete ${player.name}?`)) {
      return;
    }
    this.adminService.deletePlayer(player.id).subscribe({
      next: () => {
        this.clearForm();
        this.changed.emit();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
