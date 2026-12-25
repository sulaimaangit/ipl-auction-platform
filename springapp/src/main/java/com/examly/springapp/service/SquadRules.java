package com.examly.springapp.service;

import org.springframework.stereotype.Component;

import com.examly.springapp.configuration.SquadLimits;
import com.examly.springapp.entity.AuctionStatus;
import com.examly.springapp.entity.Player;
import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;

/**
 * Decides whether a squad has room for one more player. Only buying is checked: an admin can still correct a player.
 * As with {@link TeamBudget}, callers must hold the team's row lock.
 */
@Component
public class SquadRules {

    private final PlayerRepo playerRepo;
    private final AuctionRepo auctionRepo;
    private final SquadLimits limits;

    public SquadRules(PlayerRepo playerRepo, AuctionRepo auctionRepo, SquadLimits limits) {
        this.playerRepo = playerRepo;
        this.auctionRepo = auctionRepo;
        this.limits = limits;
    }

    /** The player a team is about to win in the live auction already takes a place. */
    public void requireRoomFor(Team team, Player player) {
        Long id = team.getId();
        if (playerRepo.countByTeamId(id) + auctionRepo.countByStatusAndHighestTeamId(AuctionStatus.LIVE, id)
                >= limits.maxPlayers()) {
            throw full(team, limits.maxPlayers() + " players");
        }
        if (player.isOverseas() && playerRepo.countByTeamIdAndOverseasTrue(id)
                + auctionRepo.countByStatusAndHighestTeamIdAndPlayerOverseasTrue(AuctionStatus.LIVE, id)
                >= limits.maxOverseas()) {
            throw full(team, limits.maxOverseas() + " overseas players");
        }
    }

    private static ConflictException full(Team team, String limit) {
        return new ConflictException(team.getName() + " cannot have more than " + limit + ".");
    }
}
