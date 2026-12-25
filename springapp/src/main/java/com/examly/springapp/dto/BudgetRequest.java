package com.examly.springapp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BudgetRequest(@NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal maximumBudget) {
}
