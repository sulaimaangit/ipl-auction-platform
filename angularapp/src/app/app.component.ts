import { Component, DestroyRef, DOCUMENT, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { NavbarComponent } from './navbar/navbar.component';
import { AuthService } from './services/auth.service';
import { ConfirmComponent } from './shared/confirm.component';
import { NoticeComponent } from './shared/notice.component';

@Component({
  selector: 'app-root',
  imports: [NavbarComponent, RouterOutlet, ConfirmComponent, NoticeComponent],
  templateUrl: './app.component.html',
})
export class AppComponent {
  constructor() {
    const auth = inject(AuthService);
    const document = inject(DOCUMENT);
    auth.refresh();

    // So a team given by an admin appears when the user comes back to this tab, without a reload.
    const onReturn = () => {
      if (document.visibilityState === 'visible') {
        auth.refresh();
      }
    };
    document.addEventListener('visibilitychange', onReturn);
    inject(DestroyRef).onDestroy(() => document.removeEventListener('visibilitychange', onReturn));
  }
}
