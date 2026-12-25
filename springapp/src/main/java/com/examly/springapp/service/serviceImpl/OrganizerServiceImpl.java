package com.examly.springapp.service.serviceImpl;

import java.time.Instant;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.entity.AuctionStatus;
import com.examly.springapp.entity.Player;
import com.examly.springapp.entity.SquadChange;
import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.exception.PlayerAlreadyAssignedException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.SquadChangeRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.service.AuctionChangedEvent;
import com.examly.springapp.service.OrganizerService;
import com.examly.springapp.service.SquadRules;
import com.examly.springapp.service.TeamBudget;
import com.examly.springapp.service.TeamService;

@Service
public class OrganizerServiceImpl implements OrganizerService {

    private final PlayerRepo playerRepo;
    private final TeamRepo teamRepo;
    private final AuctionRepo auctionRepo;
    private final SquadChangeRepo squadChangeRepo;
    private final TeamService teamService;
    private final TeamBudget teamBudget;
    private final SquadRules squadRules;
    private final ApplicationEventPublisher events;

    public OrganizerServiceImpl(PlayerRepo playerRepo, TeamRepo teamRepo, AuctionRepo auctionRepo,
            SquadChangeRepo squadChangeRepo, TeamService teamService, TeamBudget teamBudget, SquadRules squadRules,
            ApplicationEventPublisher events) {
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
        this.auctionRepo = auctionRepo;
        this.squadChangeRepo = squadChangeRepo;
        this.teamService = teamService;
        this.teamBudget = teamBudget;
        this.squadRules = squadRules;
        this.events = events;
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
        squadRules.requireRoomFor(team, player);
        teamBudget.requireCanAfford(team, player.getBiddingPrice());
        player.sellTo(team, player.getBiddingPrice());
        squadChangeRepo.save(new SquadChange(SquadChange.Type.DIRECT_SALE, player, Instant.now()));
        events.publishEvent(new AuctionChangedEvent());
        return PlayerResponse.of(player);
    }

    @Override
    @Transactional
    public PlayerResponse releasePlayerFromTeam(Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        if (!player.isSold()) {
            throw new ConflictException(player.getName() + " does not belong to a team.");
        }
        squadChangeRepo.save(new SquadChange(SquadChange.Type.RELEASE, player, Instant.now()));
        player.release();
        events.publishEvent(new AuctionChangedEvent());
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
