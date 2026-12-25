import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  Router,
  RouterStateSnapshot,
  provideRouter,
} from '@angular/router';

import { Role, User } from '../../models/user.model';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { requireLogin, requireRole } from './role.guard';

const VIRAT: User = {
  id: 1,
  username: 'virat',
  fullName: null,
  email: null,
  phone: null,
  role: 'BIDDER',
  teamId: null,
  teamName: null,
  active: true,
};

describe('Login', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => http.verify());

  function logIn(role: Role = 'BIDDER'): void {
    auth.login('virat', 'Test@1234').subscribe();
    http.expectOne('/api/user/login').flush({ token: 'abc', user: { ...VIRAT, role } });
  }

  it('remembers the user, but never the password', () => {
    logIn();
    expect(auth.user()).toEqual(VIRAT);
    expect(JSON.stringify(sessionStorage)).not.toContain('Test@1234');
    expect(localStorage.length).toBe(0);
  });

  it('stays logged out when the password is wrong', () => {
    const onError = vi.fn();
    auth.login('virat', 'wrong').subscribe({ error: onError });
    http.expectOne('/api/user/login').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(onError).toHaveBeenCalled();
    expect(auth.user()).toBeNull();
  });

  it('logs in straight after registering', () => {
    auth.register('virat', 'Test@1234').subscribe();
    const registration = http.expectOne('/api/user/register');
    expect(registration.request.body).toEqual({ username: 'virat', password: 'Test@1234' });
    registration.flush(VIRAT);
    http.expectOne('/api/user/login').flush({ token: 'abc', user: VIRAT });
    expect(auth.user()).toEqual(VIRAT);
  });

  it('picks up a team assigned by an admin', () => {
    logIn();
    auth.refresh();
    http.expectOne('/api/user/me').flush({ ...VIRAT, teamId: 7, teamName: 'RCB' });
    expect(auth.user()?.teamName).toBe('RCB');
  });

  it('keeps the login when the user changes their own name', () => {
    logIn();
    const details = { username: 'king', fullName: 'Virat K', email: '', phone: '' };
    auth.updateProfile(details).subscribe();
    const request = http.expectOne('/api/user/me');
    expect(request.request.body).toEqual(details);
    request.flush({ ...VIRAT, username: 'king', fullName: 'Virat K' });
    expect(auth.user()?.username).toBe('king');
    expect(auth.token()).toBe('abc');
  });

  it('sends the token with requests', () => {
    logIn();
    TestBed.inject(HttpClient).get('/api/team').subscribe();
    const request = http.expectOne('/api/team');
    expect(request.request.headers.get('Authorization')).toBe('Bearer abc');
    request.flush([]);
  });

  it('asks for a new login when the token is rejected', () => {
    logIn();
    TestBed.inject(HttpClient)
      .get('/api/team')
      .subscribe({ error: () => undefined });
    http.expectOne('/api/team').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(auth.user()).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('swaps the token when the password changes, and ignores what the old one still causes', () => {
    logIn();
    auth.refresh();
    auth.changePassword('Test@1234', 'New@12345').subscribe();
    http.expectOne('/api/user/me/password').flush({ token: 'new', user: VIRAT });
    expect(auth.token()).toBe('new');

    http.expectOne('/api/user/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(auth.token()).toBe('new');
  });

  describe('page access', () => {
    const open = (guard: ReturnType<typeof requireRole>) =>
      TestBed.runInInjectionContext(() =>
        String(guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)),
      );

    it('sends visitors to the login page', () => {
      expect(open(requireLogin)).toBe('/login');
      expect(open(requireRole('ADMIN'))).toBe('/login');
    });

    it('sends users without the right role to the home page', () => {
      logIn('BIDDER');
      expect(open(requireLogin)).toBe('true');
      expect(open(requireRole('ORGANIZER', 'ADMIN'))).toBe('/home');
    });

    it('lets the right role in', () => {
      logIn('ORGANIZER');
      expect(open(requireRole('ORGANIZER', 'ADMIN'))).toBe('true');
      expect(open(requireRole('ADMIN'))).toBe('/home');
    });
  });
});
