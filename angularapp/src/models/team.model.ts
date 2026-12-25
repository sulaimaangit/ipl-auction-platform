import { Player } from './player.model';

export interface Team {
  id: number;
  name: string;
  maximumBudget: number;
  spent: number;
  remainingBudget: number;
  playerCount: number;
  overseasCount: number;
}

/** The most players a team can buy. */
export interface SquadLimits {
  maxPlayers: number;
  maxOverseas: number;
}

/** Why the squad has no room for this player, or empty when it has. The backend decides. */
export function squadProblem(team: Team, player: Player, limits: SquadLimits | null): string {
  if (limits && team.playerCount >= limits.maxPlayers) {
    return `The squad is full: it has ${team.playerCount} players.`;
  }
  if (limits && player.overseas && team.overseasCount >= limits.maxOverseas) {
    return `The squad already has ${team.overseasCount} overseas players, the most allowed.`;
  }
  return '';
}

export type TeamDetails = Pick<Team, 'name' | 'maximumBudget'>;

/** Bids and past auctions only carry the team's name; this finds the id, and so the colour. */
export function teamIdsByName(teams: Team[]): Map<string, number> {
  return new Map(teams.map((team) => [team.name, team.id]));
}
