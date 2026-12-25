import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, map, switchMap, tap } from 'rxjs';

import { Role, User, UserDetails } from '../../models/user.model';
import { API_URL } from '../api';

interface Session {
  token: string;
  user: User;
}

const STORAGE_KEY = 'session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  /** Kept per browser tab, so different users can be logged in side by side. */
  private readonly session = signal<Session | null>(readStoredSession());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly token = computed(() => this.session()?.token ?? null);

  hasRole(...roles: Role[]): boolean {
    const user = this.user();
    return user !== null && roles.includes(user.role);
  }

  login(username: string, password: string): Observable<User> {
    return this.http.post<Session>(`${API_URL}/user/login`, { username, password }).pipe(
      tap((session) => this.store(session)),
      map((session) => session.user),
    );
  }

  register(username: string, password: string): Observable<User> {
    return this.http
      .post<User>(`${API_URL}/user/register`, { username, password })
      .pipe(switchMap(() => this.login(username, password)));
  }

  updateProfile(details: UserDetails): Observable<User> {
    return this.http.put<User>(`${API_URL}/user/me`, details).pipe(
      tap((user) => {
        const token = this.token();
        if (token) {
          this.store({ token, user });
        }
      }),
    );
  }

  /** Ends every other login of this user; this tab gets a new one. */
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http
      .put<Session>(`${API_URL}/user/me/password`, { currentPassword, newPassword })
      .pipe(map((session) => this.store(session)));
  }

  /** Picks up a role or team that an admin has changed since login. */
  refresh(): void {
    const token = this.token();
    if (token) {
      this.http.get<User>(`${API_URL}/user/me`).subscribe({
        next: (user) => this.store({ token, user }),
        // A rejected token is handled by the interceptor; anything else can wait until the next page.
        error: () => undefined,
      });
    }
  }

  logout(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
  }

  private store(session: Session): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.session.set(session);
  }
}

function readStoredSession(): Session | null {
  const stored = sessionStorage.getItem(STORAGE_KEY);
  return stored ? JSON.parse(stored) : null;
}
