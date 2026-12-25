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

import com.examly.springapp.dto.PlayerImportRequest;
import com.examly.springapp.dto.PlayerRequest;
import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.service.PlayerService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/player")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping
    public PlayerResponse addPlayer(@Valid @RequestBody PlayerRequest request) {
        return playerService.addPlayer(request);
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    public List<PlayerResponse> importPlayers(@Valid @RequestBody PlayerImportRequest request) {
        return playerService.addPlayers(request.players());
    }

    @PutMapping("/{playerId}")
    public PlayerResponse updatePlayer(@Valid @RequestBody PlayerRequest request, @PathVariable Long playerId) {
        return playerService.updatePlayer(request, playerId);
    }

    @GetMapping
    public List<PlayerResponse> getAllPlayers() {
        return playerService.getAllPlayer();
    }

    @GetMapping("/{playerId}")
    public PlayerResponse getPlayerById(@PathVariable Long playerId) {
        return playerService.getPlayerById(playerId);
    }

    @DeleteMapping("/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlayerById(@PathVariable Long playerId) {
        playerService.deletePlayerById(playerId);
    }
}
