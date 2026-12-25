package com.examly.springapp.exception;

import java.math.BigDecimal;

import com.examly.springapp.service.Rupees;

public class ExceedsTeamBudgetException extends ConflictException {

    public ExceedsTeamBudgetException(String teamName, BigDecimal remaining) {
        super(teamName + " only has " + Rupees.format(remaining) + " left to spend.");
    }
}
