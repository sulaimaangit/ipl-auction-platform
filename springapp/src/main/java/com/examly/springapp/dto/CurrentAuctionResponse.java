package com.examly.springapp.dto;

import java.time.Instant;

/**
 * @param auction    the live auction, or the last one if none is live; null before the first auction
 * @param serverTime lets browsers count down correctly even when their own clock is wrong
 */
public record CurrentAuctionResponse(AuctionResponse auction, Instant serverTime) {
}
