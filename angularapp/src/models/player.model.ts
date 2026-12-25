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
  overseas: boolean;
  sold: boolean;
  soldPrice: number | null;
  teamId: number | null;
  teamName: string | null;
}

export type PlayerDetails = Pick<Player, 'name' | 'age' | 'category' | 'biddingPrice' | 'overseas'>;

/** @param category one of CATEGORIES, or empty for all of them */
export function filterPlayers(players: Player[], search: string, category = ''): Player[] {
  const text = search.trim().toLowerCase();
  return players.filter(
    (player) =>
      player.name.toLowerCase().includes(text) && (!category || player.category === category),
  );
}
