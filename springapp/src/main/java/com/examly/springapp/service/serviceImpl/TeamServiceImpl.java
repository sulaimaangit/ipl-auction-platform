package com.examly.springapp.service.serviceImpl;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.TeamRequest;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.entity.Team;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.BidRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.service.TeamBudget;
import com.examly.springapp.service.TeamService;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepo teamRepo;
    private final PlayerRepo playerRepo;
    private final BidRepo bidRepo;
    private final TeamBudget teamBudget;

    public TeamServiceImpl(TeamRepo teamRepo, PlayerRepo playerRepo, BidRepo bidRepo, TeamBudget teamBudget) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.bidRepo = bidRepo;
        this.teamBudget = teamBudget;
    }

    @Override
    @Transactional
    public TeamResponse addTeam(TeamRequest request) {
        Team team = teamRepo.save(new Team(request.name(), request.maximumBudget()));
        return new TeamResponse(team.getId(), team.getName(), team.getMaximumBudget(), BigDecimal.ZERO, 0);
    }

    @Override
    @Transactional
    public TeamResponse updateTeam(Long id, TeamRequest request) {
        Team team = teamRepo.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Team"));
        BigDecimal committed = teamBudget.committed(team);
        if (request.maximumBudget().compareTo(committed) < 0) {
            throw new ConflictException(team.getName() + " has already committed " + committed.toPlainString()
                    + ", so its budget cannot be lower than that.");
        }
        team.setName(request.name());
        team.setMaximumBudget(request.maximumBudget());
        teamRepo.flush();
        return getTeamByTeamID(id);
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
        teamRepo.delete(team);
    }
}
