export interface Team {
  id: number;
  name: string;
  maximumBudget: number;
  spent: number;
  remainingBudget: number;
  playerCount: number;
}

export type TeamDetails = Pick<Team, 'name' | 'maximumBudget'>;

/** Bids and past auctions only carry the team's name; this finds the id, and so the colour. */
export function teamIdsByName(teams: Team[]): Map<string, number> {
  return new Map(teams.map((team) => [team.name, team.id]));
}
