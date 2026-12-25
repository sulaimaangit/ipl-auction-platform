package com.examly.springapp.service;

import java.math.BigDecimal;

import com.examly.springapp.dto.AuctionHistoryResponse;
import com.examly.springapp.dto.AuctionResponse;
import com.examly.springapp.dto.CurrentAuctionResponse;
import com.examly.springapp.dto.SquadChangesResponse;

public interface AuctionService {

    AuctionResponse start(Long playerId);

    AuctionResponse placeBid(Long auctionId, String username, BigDecimal amount);

    /** Ends bidding now: the highest bidder gets the player. */
    AuctionResponse close(Long auctionId);

    /** Ends bidding without selling the player. */
    AuctionResponse cancel(Long auctionId);

    /** Closes every auction whose time has run out. */
    void closeExpired();

    CurrentAuctionResponse getCurrent();

    AuctionResponse getById(Long auctionId);

    AuctionHistoryResponse getHistory(int page);

    /** Sales at the base price and releases, newest first. */
    SquadChangesResponse getSquadChanges(int page);
}
