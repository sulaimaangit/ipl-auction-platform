package com.examly.springapp.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(precision = 14, scale = 2)
    private BigDecimal maximumBudget;

    protected Team() {
    }

    public Team(String name, BigDecimal maximumBudget) {
        this.name = name;
        this.maximumBudget = maximumBudget;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getMaximumBudget() {
        return maximumBudget;
    }

    public void setMaximumBudget(BigDecimal maximumBudget) {
        this.maximumBudget = maximumBudget;
    }
}
