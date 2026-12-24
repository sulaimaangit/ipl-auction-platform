package com.examly.springapp.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.examly.springapp.entity.Auction;
import com.examly.springapp.entity.AuctionStatus;
import com.examly.springapp.entity.Bid;
import com.examly.springapp.entity.Team;

/** @param minimumNextBid null once the auction has closed */
public record AuctionResponse(Long id, AuctionStatus status, PlayerResponse player, BigDecimal startingPrice,
        BigDecimal currentPrice, Long highestTeamId, String highestTeamName, BigDecimal minimumNextBid,
        Instant startedAt, Instant endsAt, Instant closedAt, List<BidResponse> bids) {

    public record BidResponse(String teamName, BigDecimal amount, Instant placedAt) {
    }

    public static AuctionResponse of(Auction auction, List<Bid> bids, BigDecimal increment) {
        Team team = auction.getHighestTeam();
        return new AuctionResponse(auction.getId(), auction.getStatus(), PlayerResponse.of(auction.getPlayer()),
                auction.getStartingPrice(), auction.getCurrentPrice(),
                team == null ? null : team.getId(),
                team == null ? null : team.getName(),
                auction.isLive() ? auction.minimumNextBid(increment) : null,
                auction.getStartedAt(), auction.getEndsAt(), auction.getClosedAt(),
                bids.stream().map(b -> new BidResponse(b.getTeam().getName(), b.getAmount(), b.getPlacedAt())).toList());
    }
}
