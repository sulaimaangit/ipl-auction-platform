package com.examly.springapp.entity;

import java.math.BigDecimal;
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

/** A player joining or leaving a team without an auction. */
@Entity
public class SquadChange {

    public enum Type {
        /** Sold at the base price. */
        DIRECT_SALE,
        /** The team got back what it had paid. */
        RELEASE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Type type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(precision = 14, scale = 2)
    private BigDecimal price;

    private Instant happenedAt;

    protected SquadChange() {
    }

    /** Uses the player's current team and price, so create it after a sale but before a release. */
    public SquadChange(Type type, Player player, Instant happenedAt) {
        this.type = type;
        this.player = player;
        this.team = player.getTeam();
        this.price = player.getSoldPrice();
        this.happenedAt = happenedAt;
    }

    public Long getId() {
        return id;
    }

    public Type getType() {
        return type;
    }

    public Player getPlayer() {
        return player;
    }

    public Team getTeam() {
        return team;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Instant getHappenedAt() {
        return happenedAt;
    }
}
