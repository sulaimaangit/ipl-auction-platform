import { Routes } from '@angular/router';

import { AdminComponent } from './admin/admin.component';
import { AuctionComponent } from './auction/auction.component';
import { ErrorComponent } from './error/error.component';
import { HistoryComponent } from './history/history.component';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { MyTeamComponent } from './my-team/my-team.component';
import { OrganizerComponent } from './organizer/organizer.component';
import { ProfileComponent } from './profile/profile.component';
import { RegistrationComponent } from './registration/registration.component';
import { requireLogin, requireRole } from './services/role.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'home' },
  { path: 'home', title: 'BidPavilion', component: HomeComponent },
  { path: 'login', title: 'Log in | BidPavilion', component: LoginComponent },
  { path: 'register', title: 'Create account | BidPavilion', component: RegistrationComponent },
  {
    path: 'auction',
    title: 'Auction | BidPavilion',
    component: AuctionComponent,
    canActivate: [requireLogin],
  },
  {
    path: 'history',
    title: 'History | BidPavilion',
    component: HistoryComponent,
    canActivate: [requireLogin],
  },
  {
    path: 'my-team',
    title: 'My team | BidPavilion',
    component: MyTeamComponent,
    canActivate: [requireRole('BIDDER')],
  },
  {
    path: 'profile',
    title: 'Your profile | BidPavilion',
    component: ProfileComponent,
    canActivate: [requireLogin],
  },
  {
    path: 'organizer',
    title: 'Organizer | BidPavilion',
    component: OrganizerComponent,
    canActivate: [requireRole('ORGANIZER', 'ADMIN')],
  },
  {
    path: 'admin',
    title: 'Admin | BidPavilion',
    component: AdminComponent,
    canActivate: [requireRole('ADMIN')],
  },
  { path: 'error', title: 'Page not found | BidPavilion', component: ErrorComponent },
  { path: '**', redirectTo: '/error' },
];
