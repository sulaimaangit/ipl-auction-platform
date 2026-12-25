package com.examly.springapp.service.serviceImpl;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.examly.springapp.dto.PlayerRequest;
import com.examly.springapp.dto.PlayerResponse;
import com.examly.springapp.entity.Player;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.SquadChangeRepo;
import com.examly.springapp.service.AuctionChangedEvent;
import com.examly.springapp.service.PlayerService;

@Service
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepo playerRepo;
    private final AuctionRepo auctionRepo;
    private final SquadChangeRepo squadChangeRepo;
    private final ApplicationEventPublisher events;

    public PlayerServiceImpl(PlayerRepo playerRepo, AuctionRepo auctionRepo, SquadChangeRepo squadChangeRepo,
            ApplicationEventPublisher events) {
        this.playerRepo = playerRepo;
        this.auctionRepo = auctionRepo;
        this.squadChangeRepo = squadChangeRepo;
        this.events = events;
    }

    @Override
    @Transactional
    public PlayerResponse addPlayer(PlayerRequest request) {
        return addPlayers(List.of(request)).get(0);
    }

    @Override
    @Transactional
    public List<PlayerResponse> addPlayers(List<PlayerRequest> requests) {
        List<Player> players = playerRepo.saveAll(requests.stream()
                .map(request -> new Player(request.name(), request.age(), request.category(), request.biddingPrice(),
                        request.overseas()))
                .toList());
        events.publishEvent(new AuctionChangedEvent());
        return players.stream().map(PlayerResponse::of).toList();
    }

    @Override
    @Transactional
    public PlayerResponse updatePlayer(PlayerRequest request, Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        player.update(request.name(), request.age(), request.category(), request.biddingPrice(), request.overseas());
        events.publishEvent(new AuctionChangedEvent());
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
        if (auctionRepo.existsByPlayerId(playerId) || squadChangeRepo.existsByPlayerId(playerId)) {
            throw new ConflictException(player.getName() + " is part of the auction history.");
        }
        playerRepo.delete(player);
        events.publishEvent(new AuctionChangedEvent());
    }
}
