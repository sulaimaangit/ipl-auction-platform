package com.examly.springapp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.examly.springapp.configuration.SquadLimits;
import com.examly.springapp.dto.BudgetRequest;
import com.examly.springapp.dto.TeamRequest;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.service.TeamService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/team")
public class TeamController {

    private final TeamService teamService;
    private final SquadLimits squadLimits;

    public TeamController(TeamService teamService, SquadLimits squadLimits) {
        this.teamService = teamService;
        this.squadLimits = squadLimits;
    }

    @PostMapping
    public TeamResponse addTeam(@Valid @RequestBody TeamRequest request) {
        return teamService.addTeam(request);
    }

    @PutMapping("/budget")
    public List<TeamResponse> setBudgetOfAllTeams(@Valid @RequestBody BudgetRequest request) {
        return teamService.setBudgetOfAllTeams(request.maximumBudget());
    }

    @PutMapping("/{teamId}")
    public TeamResponse updateTeamById(@PathVariable Long teamId, @Valid @RequestBody TeamRequest request) {
        return teamService.updateTeam(teamId, request);
    }

    @GetMapping
    public List<TeamResponse> getAllTeam() {
        return teamService.getAllTeam();
    }

    @GetMapping("/limits")
    public SquadLimits getSquadLimits() {
        return squadLimits;
    }

    @GetMapping("/{teamId}")
    public TeamResponse getTeamById(@PathVariable Long teamId) {
        return teamService.getTeamByTeamID(teamId);
    }

    @DeleteMapping("/{teamId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeamById(@PathVariable Long teamId) {
        teamService.deleteByTeamId(teamId);
    }
}
