import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { ROLES, Role } from '../../models/user.model';
import { AuthService } from './auth.service';

/**
 * Keeps people away from pages that would not work for them. This is only a convenience:
 * the backend checks every request itself.
 */
export function requireRole(...roles: Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.user()) {
      return router.parseUrl('/login');
    }
    return auth.hasRole(...roles) || router.parseUrl('/home');
  };
}

export const requireLogin = requireRole(...ROLES);
