import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ROLE_NAMES, UserDetails, displayName } from '../../models/user.model';
import { errorMessage } from '../api';
import { AuthService } from '../services/auth.service';
import { CrestComponent } from '../shared/crest.component';
import { NewPasswordComponent } from '../shared/new-password.component';
import { NoticeService } from '../shared/notice.service';
import { UserDetailsFormComponent } from '../shared/user-details-form.component';

@Component({
  selector: 'app-profile',
  imports: [FormsModule, CrestComponent, UserDetailsFormComponent, NewPasswordComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css',
})
export class ProfileComponent {
  protected readonly auth = inject(AuthService);
  private readonly notice = inject(NoticeService);

  protected readonly displayName = displayName;
  protected readonly role = computed(() => {
    const user = this.auth.user();
    if (!user) {
      return '';
    }
    if (user.role !== 'BIDDER') {
      return ROLE_NAMES[user.role];
    }
    return user.teamName ? `Bidder for ${user.teamName}` : 'Bidder, no team yet';
  });

  protected readonly detailsError = signal('');
  protected readonly savingDetails = signal(false);

  protected readonly currentPassword = signal('');
  protected readonly newPassword = signal('');
  protected readonly passwordError = signal('');
  protected readonly savingPassword = signal(false);

  protected saveDetails(details: UserDetails): void {
    this.savingDetails.set(true);
    this.detailsError.set('');
    this.auth.updateProfile(details).subscribe({
      next: () => {
        this.savingDetails.set(false);
        this.notice.show('Your details are saved');
      },
      error: (error) => {
        this.savingDetails.set(false);
        this.detailsError.set(errorMessage(error));
      },
    });
  }

  protected changePassword(fields: NewPasswordComponent): void {
    this.savingPassword.set(true);
    this.passwordError.set('');
    this.auth.changePassword(this.currentPassword(), this.newPassword()).subscribe({
      next: () => {
        this.savingPassword.set(false);
        this.currentPassword.set('');
        fields.clear();
        this.notice.show('Your password is changed, and other devices are logged out');
      },
      error: (error) => {
        this.savingPassword.set(false);
        this.passwordError.set(errorMessage(error));
      },
    });
  }
}
