import { HttpErrorResponse } from '@angular/common/http';

/**
 * The backend is reached through the same address as the website: `ng serve` forwards
 * these requests to it (see proxy.conf.json), and a production web server should too.
 */
export const API_URL = '/api';

/** What to tell the user when a request fails. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (typeof error.error?.detail === 'string') {
      return error.error.detail;
    }
    if (error.status === 403) {
      return 'You are not allowed to do that.';
    }
    if (error.status === 0 || error.status >= 500) {
      return 'The server is not responding. Check that it is running and try again.';
    }
  }
  return 'Something went wrong. Please try again.';
}
