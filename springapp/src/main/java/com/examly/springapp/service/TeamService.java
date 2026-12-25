package com.examly.springapp.service;

import java.math.BigDecimal;
import java.util.List;

import com.examly.springapp.dto.TeamRequest;
import com.examly.springapp.dto.TeamResponse;

public interface TeamService {

    TeamResponse addTeam(TeamRequest request);

    TeamResponse updateTeam(Long id, TeamRequest request);

    /** Changes every team, or none when one of them has already committed more than this. */
    List<TeamResponse> setBudgetOfAllTeams(BigDecimal maximumBudget);

    List<TeamResponse> getAllTeam();

    TeamResponse getTeamByTeamID(Long teamId);

    void deleteByTeamId(Long teamId);
}
