package com.examly.springapp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PlayerRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Min(10) @Max(70) Integer age,
        @NotNull
        @Pattern(regexp = "Batsman|Batswomen|Bowler|All-Rounder|Wicket Keeper|Fielder",
                message = "must be Batsman, Batswomen, Bowler, All-Rounder, Wicket Keeper or Fielder")
        String category,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal biddingPrice,
        Boolean overseas) {

    /** Leaving it out means no. */
    public PlayerRequest {
        overseas = Boolean.TRUE.equals(overseas);
    }
}
