package com.examly.springapp.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer age;
    private String category;

    /** The base price: what bidding starts at. */
    @Column(precision = 14, scale = 2)
    private BigDecimal biddingPrice;

    private boolean overseas;

    private boolean sold;

    /** What the team paid; null while the player is unsold. */
    @Column(precision = 14, scale = 2)
    private BigDecimal soldPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    protected Player() {
    }

    public Player(String name, Integer age, String category, BigDecimal biddingPrice, boolean overseas) {
        update(name, age, category, biddingPrice, overseas);
    }

    public final void update(String name, Integer age, String category, BigDecimal biddingPrice, boolean overseas) {
        this.name = name;
        this.age = age;
        this.category = category;
        this.biddingPrice = biddingPrice;
        this.overseas = overseas;
    }

    public void sellTo(Team team, BigDecimal price) {
        this.team = team;
        this.soldPrice = price;
        this.sold = true;
    }

    public void release() {
        this.team = null;
        this.soldPrice = null;
        this.sold = false;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Integer getAge() {
        return age;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getBiddingPrice() {
        return biddingPrice;
    }

    public boolean isOverseas() {
        return overseas;
    }

    public boolean isSold() {
        return sold;
    }

    public BigDecimal getSoldPrice() {
        return soldPrice;
    }

    public Team getTeam() {
        return team;
    }
}
