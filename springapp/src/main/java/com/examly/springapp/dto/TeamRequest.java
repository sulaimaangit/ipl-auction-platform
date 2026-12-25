package com.examly.springapp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TeamRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal maximumBudget) {

    public TeamRequest {
        name = name == null ? null : name.strip();
    }
}
