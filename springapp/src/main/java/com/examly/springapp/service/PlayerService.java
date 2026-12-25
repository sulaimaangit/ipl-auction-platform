package com.examly.springapp.service;

import java.util.List;

import com.examly.springapp.dto.PlayerRequest;
import com.examly.springapp.dto.PlayerResponse;

public interface PlayerService {

    PlayerResponse addPlayer(PlayerRequest request);

    /** Adds all of them, or none when something is wrong. */
    List<PlayerResponse> addPlayers(List<PlayerRequest> requests);

    PlayerResponse updatePlayer(PlayerRequest request, Long playerId);

    List<PlayerResponse> getAllPlayer();

    PlayerResponse getPlayerById(Long playerId);

    void deletePlayerById(Long playerId);
}
