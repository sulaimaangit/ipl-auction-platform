package com.examly.springapp.exception;

import java.math.BigDecimal;

public class ExceedsTeamBudgetException extends ConflictException {

    public ExceedsTeamBudgetException(String teamName, BigDecimal remaining) {
        super(teamName + " only has " + remaining.toPlainString() + " left to spend.");
    }
}
