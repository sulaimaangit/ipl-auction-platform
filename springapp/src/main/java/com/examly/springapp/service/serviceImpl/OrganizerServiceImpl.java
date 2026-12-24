package com.examly.springapp.service.serviceImpl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.entity.AuctionStatus;
import com.examly.springapp.entity.Player;
import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.exception.PlayerAlreadyAssignedException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.service.OrganizerService;
import com.examly.springapp.service.TeamBudget;
import com.examly.springapp.service.TeamService;

@Service
public class OrganizerServiceImpl implements OrganizerService {

    private final PlayerRepo playerRepo;
    private final TeamRepo teamRepo;
    private final AuctionRepo auctionRepo;
    private final TeamService teamService;
    private final TeamBudget teamBudget;

    public OrganizerServiceImpl(PlayerRepo playerRepo, TeamRepo teamRepo, AuctionRepo auctionRepo,
            TeamService teamService, TeamBudget teamBudget) {
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
        this.auctionRepo = auctionRepo;
        this.teamService = teamService;
        this.teamBudget = teamBudget;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponse> getSoldPlayers() {
        return toResponses(playerRepo.findBySoldOrderById(true));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponse> getUnSoldPlayers(String category) {
        return toResponses(ALL_CATEGORIES.equals(category)
                ? playerRepo.findBySoldOrderById(false)
                : playerRepo.findBySoldAndCategoryOrderById(false, category));
    }

    @Override
    @Transactional
    public PlayerResponse assignPlayerToTeam(Long teamId, Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        if (player.isSold()) {
            throw new PlayerAlreadyAssignedException(player.getName());
        }
        if (auctionRepo.existsByPlayerIdAndStatus(playerId, AuctionStatus.LIVE)) {
            throw new ConflictException(player.getName() + " is being auctioned right now.");
        }
        Team team = teamRepo.findByIdForUpdate(teamId).orElseThrow(() -> new NotFoundException("Team"));
        teamBudget.requireCanAfford(team, player.getBiddingPrice());
        player.sellTo(team, player.getBiddingPrice());
        return PlayerResponse.of(player);
    }

    @Override
    @Transactional
    public PlayerResponse releasePlayerFromTeam(Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        if (!player.isSold()) {
            throw new ConflictException(player.getName() + " does not belong to a team.");
        }
        player.release();
        return PlayerResponse.of(player);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponse> getPlayerListByTeamId(Long teamId) {
        return toResponses(playerRepo.findByTeamIdOrderById(teamId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponse> findPlayersByCategory(String category) {
        return toResponses(ALL_CATEGORIES.equals(category)
                ? playerRepo.findAllByOrderById()
                : playerRepo.findByCategoryOrderById(category));
    }

    @Override
    public List<TeamResponse> getAllTeams() {
        return teamService.getAllTeam();
    }

    private static List<PlayerResponse> toResponses(List<Player> players) {
        return players.stream().map(PlayerResponse::of).toList();
    }
}
