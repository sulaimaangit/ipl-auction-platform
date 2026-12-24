package com.examly.springapp.entity;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** One attempt at selling one player. */
@Entity
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private Player player;

    @Enumerated(EnumType.STRING)
    private AuctionStatus status;

    @Column(precision = 14, scale = 2)
    private BigDecimal startingPrice;

    /** The highest bid so far; null until someone bids. */
    @Column(precision = 14, scale = 2)
    private BigDecimal currentPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_team_id")
    private Team highestTeam;

    private Instant startedAt;
    private Instant endsAt;
    private Instant closedAt;

    protected Auction() {
    }

    public Auction(Player player, Instant startedAt, Duration duration) {
        this.player = player;
        this.status = AuctionStatus.LIVE;
        this.startingPrice = player.getBiddingPrice();
        this.startedAt = startedAt;
        this.endsAt = startedAt.plus(duration);
    }

    public boolean isLive() {
        return status == AuctionStatus.LIVE;
    }

    public boolean acceptsBidsAt(Instant now) {
        return isLive() && now.isBefore(endsAt);
    }

    public BigDecimal minimumNextBid(BigDecimal increment) {
        return currentPrice == null ? startingPrice : currentPrice.add(increment);
    }

    public void recordBid(Team team, BigDecimal amount, Instant now, Duration extension) {
        this.highestTeam = team;
        this.currentPrice = amount;
        Instant extended = now.plus(extension);
        if (extended.isAfter(endsAt)) {
            this.endsAt = extended;
        }
    }

    public void close(AuctionStatus outcome, Instant now) {
        this.status = outcome;
        this.closedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Player getPlayer() {
        return player;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public BigDecimal getStartingPrice() {
        return startingPrice;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public Team getHighestTeam() {
        return highestTeam;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}
