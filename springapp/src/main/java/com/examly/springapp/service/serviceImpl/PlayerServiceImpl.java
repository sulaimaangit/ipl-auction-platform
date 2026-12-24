package com.examly.springapp.service.serviceImpl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.PlayerRequest;
import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.entity.Player;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.service.PlayerService;

@Service
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepo playerRepo;
    private final AuctionRepo auctionRepo;

    public PlayerServiceImpl(PlayerRepo playerRepo, AuctionRepo auctionRepo) {
        this.playerRepo = playerRepo;
        this.auctionRepo = auctionRepo;
    }

    @Override
    @Transactional
    public PlayerResponse addPlayer(PlayerRequest request) {
        return PlayerResponse.of(playerRepo.save(
                new Player(request.name(), request.age(), request.category(), request.biddingPrice())));
    }

    @Override
    @Transactional
    public PlayerResponse updatePlayer(PlayerRequest request, Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        player.update(request.name(), request.age(), request.category(), request.biddingPrice());
        return PlayerResponse.of(player);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponse> getAllPlayer() {
        return playerRepo.findAllByOrderById().stream().map(PlayerResponse::of).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlayerResponse getPlayerById(Long playerId) {
        return playerRepo.findById(playerId)
                .map(PlayerResponse::of)
                .orElseThrow(() -> new NotFoundException("Player"));
    }

    @Override
    @Transactional
    public void deletePlayerById(Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        if (player.isSold()) {
            throw new ConflictException(player.getName() + " belongs to a team. Release them first.");
        }
        if (auctionRepo.existsByPlayerId(playerId)) {
            throw new ConflictException(player.getName() + " is part of the auction history.");
        }
        playerRepo.delete(player);
    }
}
