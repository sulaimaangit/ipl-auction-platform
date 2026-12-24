package com.examly.springapp.service;

import java.util.List;

import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.dto.TeamResponse;

public interface OrganizerService {

    /** The category filter value that means "no filter". */
    String ALL_CATEGORIES = "All";

    List<PlayerResponse> getSoldPlayers();

    List<PlayerResponse> getUnSoldPlayers(String category);

    /** Sells a player at their base price without an auction. */
    PlayerResponse assignPlayerToTeam(Long teamId, Long playerId);

    PlayerResponse releasePlayerFromTeam(Long playerId);

    List<PlayerResponse> getPlayerListByTeamId(Long teamId);

    List<PlayerResponse> findPlayersByCategory(String category);

    List<TeamResponse> getAllTeams();
}
