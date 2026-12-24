package com.examly.springapp.service;

import java.util.List;

import com.examly.springapp.dto.TeamRequest;
import com.examly.springapp.dto.TeamResponse;

public interface TeamService {

    TeamResponse addTeam(TeamRequest request);

    TeamResponse updateTeam(Long id, TeamRequest request);

    List<TeamResponse> getAllTeam();

    TeamResponse getTeamByTeamID(Long teamId);

    void deleteByTeamId(Long teamId);
}
