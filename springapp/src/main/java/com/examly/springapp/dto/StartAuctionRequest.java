package com.examly.springapp.dto;

import jakarta.validation.constraints.NotNull;

public record StartAuctionRequest(@NotNull Long playerId) {
}
