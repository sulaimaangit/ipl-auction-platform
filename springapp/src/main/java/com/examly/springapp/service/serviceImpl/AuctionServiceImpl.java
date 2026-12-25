package com.examly.springapp.service.serviceImpl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.examly.springapp.configuration.AuctionProperties;
import com.examly.springapp.dto.AuctionHistoryResponse;
import com.examly.springapp.dto.AuctionResponse;
import com.examly.springapp.dto.CurrentAuctionResponse;
import com.examly.springapp.dto.SquadChangesResponse;
import com.examly.springapp.entity.Auction;
import com.examly.springapp.entity.AuctionStatus;
import com.examly.springapp.entity.Bid;
import com.examly.springapp.entity.Player;
import com.examly.springapp.entity.SquadChange;
import com.examly.springapp.entity.Team;
import com.examly.springapp.entity.User;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.exception.PlayerAlreadyAssignedException;
import com.examly.springapp.repository.AuctionRepo;
import com.examly.springapp.repository.BidRepo;
import com.examly.springapp.repository.PlayerRepo;
import com.examly.springapp.repository.SquadChangeRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.repository.UserRepo;
import com.examly.springapp.service.AuctionChangedEvent;
import com.examly.springapp.service.AuctionService;
import com.examly.springapp.service.Rupees;
import com.examly.springapp.service.SquadRules;
import com.examly.springapp.service.TeamBudget;

/**
 * Bids, sales and closing all race with each other, so each one locks the rows it depends on.
 * To avoid deadlocks, locks are always taken in the order auction, player, team.
 */
@Service
public class AuctionServiceImpl implements AuctionService {

    private static final int HISTORY_PAGE_SIZE = 20;

    private final AuctionRepo auctionRepo;
    private final BidRepo bidRepo;
    private final PlayerRepo playerRepo;
    private final TeamRepo teamRepo;
    private final UserRepo userRepo;
    private final SquadChangeRepo squadChangeRepo;
    private final TeamBudget teamBudget;
    private final SquadRules squadRules;
    private final AuctionProperties properties;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    public AuctionServiceImpl(AuctionRepo auctionRepo, BidRepo bidRepo, PlayerRepo playerRepo, TeamRepo teamRepo,
            UserRepo userRepo, SquadChangeRepo squadChangeRepo, TeamBudget teamBudget, SquadRules squadRules,
            AuctionProperties properties, ApplicationEventPublisher events, TransactionTemplate transaction) {
        this.auctionRepo = auctionRepo;
        this.bidRepo = bidRepo;
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
        this.userRepo = userRepo;
        this.squadChangeRepo = squadChangeRepo;
        this.teamBudget = teamBudget;
        this.squadRules = squadRules;
        this.properties = properties;
        this.events = events;
        this.transaction = transaction;
    }

    @Override
    @Transactional
    public AuctionResponse start(Long playerId) {
        Player player = playerRepo.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player"));
        if (player.isSold()) {
            throw new PlayerAlreadyAssignedException(player.getName());
        }
        if (auctionRepo.existsByStatus(AuctionStatus.LIVE)) {
            throw new ConflictException("Another player is being auctioned. Finish that auction first.");
        }
        Auction auction = auctionRepo.saveAndFlush(new Auction(player, Instant.now(), properties.duration()));
        events.publishEvent(new AuctionChangedEvent());
        return toResponse(auction);
    }

    @Override
    @Transactional
    public AuctionResponse placeBid(Long auctionId, String username, BigDecimal amount) {
        Auction auction = lockAuction(auctionId);
        Instant now = Instant.now();
        if (!auction.acceptsBidsAt(now)) {
            throw new ConflictException("Bidding has closed.");
        }
        User user = userRepo.findByUsernameIgnoreCase(username).orElseThrow(() -> new NotFoundException("User"));
        if (user.getTeam() == null) {
            throw new ConflictException("You need a team to bid. Ask an admin to assign you to one.");
        }
        Long teamId = user.getTeam().getId();
        if (auction.getHighestTeam() != null && auction.getHighestTeam().getId().equals(teamId)) {
            throw new ConflictException("Your team already has the highest bid.");
        }
        BigDecimal minimum = auction.minimumNextBid(properties.minIncrement());
        if (amount.compareTo(minimum) < 0) {
            throw new ConflictException("The next bid must be at least " + Rupees.format(minimum) + ".");
        }
        Team team = teamRepo.findByIdForUpdate(teamId).orElseThrow(() -> new NotFoundException("Team"));
        squadRules.requireRoomFor(team, auction.getPlayer());
        teamBudget.requireCanAfford(team, amount);

        auction.recordBid(team, amount, now, properties.bidExtension());
        bidRepo.saveAndFlush(new Bid(auction, team, user, amount, now));
        events.publishEvent(new AuctionChangedEvent());
        return toResponse(auction);
    }

    @Override
    @Transactional
    public AuctionResponse close(Long auctionId) {
        Auction auction = lockLiveAuction(auctionId);
        settle(auction);
        return toResponse(auction);
    }

    @Override
    @Transactional
    public AuctionResponse cancel(Long auctionId) {
        Auction auction = lockLiveAuction(auctionId);
        auction.close(AuctionStatus.CANCELLED, Instant.now());
        events.publishEvent(new AuctionChangedEvent());
        return toResponse(auction);
    }

    @Override
    public void closeExpired() {
        for (Long id : auctionRepo.findExpiredIds(Instant.now())) {
            transaction.executeWithoutResult(status -> {
                Auction auction = lockAuction(id);
                // A last-second bid may have extended it, or the organizer may have closed it.
                if (auction.isLive() && !auction.acceptsBidsAt(Instant.now())) {
                    settle(auction);
                }
            });
        }
    }

    private void settle(Auction auction) {
        if (auction.getHighestTeam() == null) {
            auction.close(AuctionStatus.UNSOLD, Instant.now());
        } else {
            Player player = playerRepo.findByIdForUpdate(auction.getPlayer().getId()).orElseThrow();
            Team team = teamRepo.findByIdForUpdate(auction.getHighestTeam().getId()).orElseThrow();
            player.sellTo(team, auction.getCurrentPrice());
            auction.close(AuctionStatus.SOLD, Instant.now());
        }
        events.publishEvent(new AuctionChangedEvent());
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentAuctionResponse getCurrent() {
        AuctionResponse auction = auctionRepo.findFirstByOrderByIdDesc().map(this::toResponse).orElse(null);
        return new CurrentAuctionResponse(auction, Instant.now());
    }

    @Override
    @Transactional(readOnly = true)
    public AuctionResponse getById(Long auctionId) {
        return auctionRepo.findWithDetailsById(auctionId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Auction"));
    }

    @Override
    @Transactional(readOnly = true)
    public AuctionHistoryResponse getHistory(int page) {
        Page<Auction> result = auctionRepo.findByStatusInOrderByIdDesc(
                EnumSet.complementOf(EnumSet.of(AuctionStatus.LIVE)),
                PageRequest.of(Math.max(page, 0), HISTORY_PAGE_SIZE));
        return new AuctionHistoryResponse(
                result.map(AuctionHistoryResponse.Item::of).getContent(), result.getNumber(), result.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public SquadChangesResponse getSquadChanges(int page) {
        Page<SquadChange> result =
                squadChangeRepo.findAllByOrderByIdDesc(PageRequest.of(Math.max(page, 0), HISTORY_PAGE_SIZE));
        return new SquadChangesResponse(
                result.map(SquadChangesResponse.Item::of).getContent(), result.getNumber(), result.getTotalPages());
    }

    private Auction lockAuction(Long id) {
        return auctionRepo.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Auction"));
    }

    private Auction lockLiveAuction(Long id) {
        Auction auction = lockAuction(id);
        if (!auction.isLive()) {
            throw new ConflictException("This auction has already finished.");
        }
        return auction;
    }

    private AuctionResponse toResponse(Auction auction) {
        return AuctionResponse.of(auction, bidRepo.findByAuctionIdOrderByAmountDesc(auction.getId()),
                properties.minIncrement());
    }
}
