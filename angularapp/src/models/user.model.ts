export const ROLES = ['BIDDER', 'ORGANIZER', 'ADMIN'] as const;

export type Role = (typeof ROLES)[number];

export interface User {
  id: number;
  username: string;
  role: Role;
  teamId: number | null;
  teamName: string | null;
}
