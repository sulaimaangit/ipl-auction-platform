import { Routes } from '@angular/router';

import { AdminComponent } from './admin/admin.component';
import { AuctionComponent } from './auction/auction.component';
import { ErrorComponent } from './error/error.component';
import { HistoryComponent } from './history/history.component';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { OrganizerComponent } from './organizer/organizer.component';
import { RegistrationComponent } from './registration/registration.component';
import { requireLogin, requireRole } from './services/role.guard';

export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'home', component: HomeComponent },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegistrationComponent },
  { path: 'auction', component: AuctionComponent, canActivate: [requireLogin] },
  { path: 'history', component: HistoryComponent, canActivate: [requireLogin] },
  {
    path: 'organizer',
    component: OrganizerComponent,
    canActivate: [requireRole('ORGANIZER', 'ADMIN')],
  },
  { path: 'admin', component: AdminComponent, canActivate: [requireRole('ADMIN')] },
  { path: 'error', component: ErrorComponent },
  { path: '**', redirectTo: '/error' },
];
