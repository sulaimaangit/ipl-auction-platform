package com.examly.springapp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.service.OrganizerService;

@RestController
@RequestMapping("/api/organizer")
public class OrganizerController {

    private final OrganizerService organizerService;

    public OrganizerController(OrganizerService organizerService) {
        this.organizerService = organizerService;
    }

    @PostMapping("/assign-player/{teamId}/{playerId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerResponse addPlayerToTeam(@PathVariable Long teamId, @PathVariable Long playerId) {
        return organizerService.assignPlayerToTeam(teamId, playerId);
    }

    @PutMapping("/release-player/{playerId}")
    public PlayerResponse releasePlayerById(@PathVariable Long playerId) {
        return organizerService.releasePlayerFromTeam(playerId);
    }

    @GetMapping("/sold-players")
    public List<PlayerResponse> getSoldPlayers() {
        return organizerService.getSoldPlayers();
    }

    @GetMapping("/unsold-players")
    public List<PlayerResponse> getUnSoldPlayers(
            @RequestParam(defaultValue = OrganizerService.ALL_CATEGORIES) String category) {
        return organizerService.getUnSoldPlayers(category);
    }

    @GetMapping("/player-list/{teamId}")
    public List<PlayerResponse> getPlayerListByTeamId(@PathVariable Long teamId) {
        return organizerService.getPlayerListByTeamId(teamId);
    }

    @GetMapping("/player-list/category/{category}")
    public List<PlayerResponse> getPlayerByCategory(@PathVariable String category) {
        return organizerService.findPlayersByCategory(category);
    }

    @GetMapping("/team-list")
    public List<TeamResponse> getAllTeams() {
        return organizerService.getAllTeams();
    }
}
