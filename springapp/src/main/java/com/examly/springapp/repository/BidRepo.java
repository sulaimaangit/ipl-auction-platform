package com.examly.springapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.examly.springapp.entity.Bid;

public interface BidRepo extends JpaRepository<Bid, Long> {

    @EntityGraph(attributePaths = "team")
    List<Bid> findByAuctionIdOrderByAmountDesc(Long auctionId);

    boolean existsByTeamId(Long teamId);

    boolean existsByUserUserId(Long userId);
}
