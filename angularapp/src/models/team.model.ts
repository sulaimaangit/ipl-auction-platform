export interface Team {
  id: number;
  name: string;
  maximumBudget: number;
  spent: number;
  remainingBudget: number;
  playerCount: number;
}

export type TeamDetails = Pick<Team, 'name' | 'maximumBudget'>;
