package com.examly.springapp.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ExceedsTeamBudgetException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;

/**
 * The one place that decides what a team can afford.
 * Callers must hold the team's row lock ({@code TeamRepo.findByIdForUpdate}), or two purchases could both pass.
 */
@Component
public class TeamBudget {

    private final PlayerRepo playerRepo;
    private final AuctionRepo auctionRepo;

    public TeamBudget(PlayerRepo playerRepo, AuctionRepo auctionRepo) {
        this.playerRepo = playerRepo;
        this.auctionRepo = auctionRepo;
    }

    /** Money already spent plus the team's leading bid in the live auction, if it has one. */
    public BigDecimal committed(Team team) {
        return playerRepo.sumSoldPriceByTeam(team.getId()).add(auctionRepo.sumLiveBidsByTeam(team.getId()));
    }

    public void requireCanAfford(Team team, BigDecimal price) {
        BigDecimal remaining = team.getMaximumBudget().subtract(committed(team));
        if (price.compareTo(remaining) > 0) {
            throw new ExceedsTeamBudgetException(team.getName(), remaining);
        }
    }
}
