package com.examly.springapp.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TeamResponse(Long id, String name, BigDecimal maximumBudget, BigDecimal spent, long playerCount,
        long overseasCount) {

    @JsonProperty
    public BigDecimal remainingBudget() {
        return maximumBudget.subtract(spent);
    }
}
