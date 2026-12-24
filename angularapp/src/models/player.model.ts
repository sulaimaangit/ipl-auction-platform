export const CATEGORIES = [
  'Batsman',
  'Batswomen',
  'Bowler',
  'All-Rounder',
  'Wicket Keeper',
  'Fielder',
] as const;

export interface Player {
  id: number;
  name: string;
  age: number;
  category: string;
  /** The base price: what bidding starts at. */
  biddingPrice: number;
  sold: boolean;
  soldPrice: number | null;
  teamId: number | null;
  teamName: string | null;
}

export type PlayerDetails = Pick<Player, 'name' | 'age' | 'category' | 'biddingPrice'>;
