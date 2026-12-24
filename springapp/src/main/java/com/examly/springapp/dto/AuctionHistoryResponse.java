package com.examly.springapp.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.examly.springapp.entity.Auction;
import com.examly.springapp.entity.AuctionStatus;

public record AuctionHistoryResponse(List<Item> items, int page, int totalPages) {

    public record Item(Long id, String playerName, String category, AuctionStatus status, BigDecimal startingPrice,
            BigDecimal finalPrice, String teamName, Instant closedAt) {

        public static Item of(Auction auction) {
            boolean sold = auction.getStatus() == AuctionStatus.SOLD;
            return new Item(auction.getId(), auction.getPlayer().getName(), auction.getPlayer().getCategory(),
                    auction.getStatus(), auction.getStartingPrice(),
                    sold ? auction.getCurrentPrice() : null,
                    sold ? auction.getHighestTeam().getName() : null,
                    auction.getClosedAt());
        }
    }
}
