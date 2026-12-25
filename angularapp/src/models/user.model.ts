export const ROLES = ['BIDDER', 'ORGANIZER', 'ADMIN'] as const;

export type Role = (typeof ROLES)[number];

export const ROLE_NAMES: Record<Role, string> = {
  BIDDER: 'Bidder',
  ORGANIZER: 'Organizer',
  ADMIN: 'Admin',
};

/** What users can change about themselves. All but the username may be empty. */
export interface UserDetails {
  username: string;
  fullName: string | null;
  email: string | null;
  phone: string | null;
}

export interface User extends UserDetails {
  id: number;
  role: Role;
  teamId: number | null;
  teamName: string | null;
  /** False when an admin has disabled the account. */
  active: boolean;
}

export function displayName(user: User): string {
  return user.fullName ?? user.username;
}
