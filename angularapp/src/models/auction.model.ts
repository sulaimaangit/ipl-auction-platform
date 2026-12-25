import { Player } from './player.model';

export type AuctionStatus = 'LIVE' | 'SOLD' | 'UNSOLD' | 'CANCELLED';

export interface Bid {
  teamName: string;
  amount: number;
  placedAt: string;
}

export interface Auction {
  id: number;
  status: AuctionStatus;
  player: Player;
  startingPrice: number;
  currentPrice: number | null;
  highestTeamId: number | null;
  highestTeamName: string | null;
  /** Null once the auction has closed. */
  minimumNextBid: number | null;
  startedAt: string;
  endsAt: string;
  closedAt: string | null;
  /** Highest first. */
  bids: Bid[];
}

export interface CurrentAuction {
  /** The live auction, or the last one if none is live; null before the first auction. */
  auction: Auction | null;
  serverTime: string;
}

export interface AuctionHistoryItem {
  id: number;
  playerName: string;
  category: string;
  status: AuctionStatus;
  startingPrice: number;
  finalPrice: number | null;
  teamName: string | null;
  closedAt: string;
}

/** A player joining or leaving a team without an auction. */
export interface SquadChange {
  id: number;
  type: 'DIRECT_SALE' | 'RELEASE';
  playerName: string;
  category: string;
  teamName: string;
  price: number;
  happenedAt: string;
}

export interface SquadChanges {
  items: SquadChange[];
  page: number;
  totalPages: number;
}

export interface AuctionHistory {
  items: AuctionHistoryItem[];
  page: number;
  totalPages: number;
}
