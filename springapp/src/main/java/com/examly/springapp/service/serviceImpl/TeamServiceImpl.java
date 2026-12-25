package com.examly.springapp.service.serviceImpl;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.TeamRequest;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.BidRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.SquadChangeRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.service.AuctionChangedEvent;
import com.examly.springapp.service.Rupees;
import com.examly.springapp.service.TeamBudget;
import com.examly.springapp.service.TeamService;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepo teamRepo;
    private final PlayerRepo playerRepo;
    private final BidRepo bidRepo;
    private final SquadChangeRepo squadChangeRepo;
    private final TeamBudget teamBudget;
    private final ApplicationEventPublisher events;

    public TeamServiceImpl(TeamRepo teamRepo, PlayerRepo playerRepo, BidRepo bidRepo, SquadChangeRepo squadChangeRepo,
            TeamBudget teamBudget, ApplicationEventPublisher events) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.bidRepo = bidRepo;
        this.squadChangeRepo = squadChangeRepo;
        this.teamBudget = teamBudget;
        this.events = events;
    }

    @Override
    @Transactional
    public TeamResponse addTeam(TeamRequest request) {
        if (teamRepo.existsByNameIgnoreCase(request.name())) {
            throw nameTaken(request.name());
        }
        Team team = teamRepo.save(new Team(request.name(), request.maximumBudget()));
        events.publishEvent(new AuctionChangedEvent());
        return new TeamResponse(team.getId(), team.getName(), team.getMaximumBudget(), BigDecimal.ZERO, 0, 0);
    }

    @Override
    @Transactional
    public TeamResponse updateTeam(Long id, TeamRequest request) {
        Team team = teamRepo.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Team"));
        if (teamRepo.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw nameTaken(request.name());
        }
        BigDecimal committed = teamBudget.committed(team);
        if (request.maximumBudget().compareTo(committed) < 0) {
            throw new ConflictException(team.getName() + " has already committed " + Rupees.format(committed)
                    + ", so its budget cannot be lower than that.");
        }
        team.setName(request.name());
        team.setMaximumBudget(request.maximumBudget());
        teamRepo.flush();
        events.publishEvent(new AuctionChangedEvent());
        return getTeamByTeamID(id);
    }

    private static ConflictException nameTaken(String name) {
        return new ConflictException("There is already a team called " + name + ".");
    }

    @Override
    @Transactional
    public List<TeamResponse> setBudgetOfAllTeams(BigDecimal maximumBudget) {
        List<Team> teams = teamRepo.findAllForUpdate();
        String overLimit = teams.stream()
                .filter(team -> teamBudget.committed(team).compareTo(maximumBudget) > 0)
                .map(Team::getName)
                .collect(Collectors.joining(", "));
        if (!overLimit.isEmpty()) {
            throw new ConflictException("No budget was changed, because these teams have already committed more than that: "
                    + overLimit + ".");
        }
        teams.forEach(team -> team.setMaximumBudget(maximumBudget));
        teamRepo.flush();
        events.publishEvent(new AuctionChangedEvent());
        return teamRepo.findSummaries();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamResponse> getAllTeam() {
        return teamRepo.findSummaries();
    }

    @Override
    @Transactional(readOnly = true)
    public TeamResponse getTeamByTeamID(Long teamId) {
        return teamRepo.findSummary(teamId).orElseThrow(() -> new NotFoundException("Team"));
    }

    @Override
    @Transactional
    public void deleteByTeamId(Long teamId) {
        Team team = teamRepo.findByIdForUpdate(teamId).orElseThrow(() -> new NotFoundException("Team"));
        if (playerRepo.existsByTeamId(teamId)) {
            throw new ConflictException(team.getName() + " still has players. Release them first.");
        }
        if (bidRepo.existsByTeamId(teamId)) {
            throw new ConflictException(team.getName() + " has placed bids, so it is part of the auction history.");
        }
        if (squadChangeRepo.existsByTeamId(teamId)) {
            throw new ConflictException(team.getName() + " has had players, so it is part of the auction history.");
        }
        teamRepo.delete(team);
        events.publishEvent(new AuctionChangedEvent());
    }
}
