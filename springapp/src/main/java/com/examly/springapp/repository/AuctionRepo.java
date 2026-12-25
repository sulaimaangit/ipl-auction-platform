package com.examly.springapp.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.examly.springapp.entity.Auction;
import com.examly.springapp.entity.AuctionStatus;

import jakarta.persistence.LockModeType;

public interface AuctionRepo extends JpaRepository<Auction, Long> {

    boolean existsByStatus(AuctionStatus status);

    boolean existsByPlayerId(Long playerId);

    boolean existsByPlayerIdAndStatus(Long playerId, AuctionStatus status);

    @EntityGraph(attributePaths = {"player", "highestTeam"})
    Optional<Auction> findFirstByOrderByIdDesc();

    @EntityGraph(attributePaths = {"player", "highestTeam"})
    Optional<Auction> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"player", "highestTeam"})
    Page<Auction> findByStatusInOrderByIdDesc(Collection<AuctionStatus> statuses, Pageable pageable);

    @Query("select a.id from Auction a where a.status = LIVE and a.endsAt <= :now")
    List<Long> findExpiredIds(Instant now);

    /** What the team would owe if the live auction closed now. */
    @Query("select coalesce(sum(a.currentPrice), 0) from Auction a where a.status = LIVE and a.highestTeam.id = :teamId")
    BigDecimal sumLiveBidsByTeam(Long teamId);

    long countByStatusAndHighestTeamId(AuctionStatus status, Long teamId);

    long countByStatusAndHighestTeamIdAndPlayerOverseasTrue(AuctionStatus status, Long teamId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findByIdForUpdate(Long id);
}
