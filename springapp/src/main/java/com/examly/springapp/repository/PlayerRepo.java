package com.examly.springapp.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.examly.springapp.entity.Player;

import jakarta.persistence.LockModeType;

public interface PlayerRepo extends JpaRepository<Player, Long> {

    @EntityGraph(attributePaths = "team")
    List<Player> findAllByOrderById();

    @EntityGraph(attributePaths = "team")
    List<Player> findBySoldOrderById(boolean sold);

    @EntityGraph(attributePaths = "team")
    List<Player> findBySoldAndCategoryOrderById(boolean sold, String category);

    @EntityGraph(attributePaths = "team")
    List<Player> findByCategoryOrderById(String category);

    @EntityGraph(attributePaths = "team")
    List<Player> findByTeamIdOrderById(Long teamId);

    boolean existsByTeamId(Long teamId);

    long countByTeamId(Long teamId);

    long countByTeamIdAndOverseasTrue(Long teamId);

    @Query("select coalesce(sum(p.soldPrice), 0) from Player p where p.team.id = :teamId")
    BigDecimal sumSoldPriceByTeam(Long teamId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Player p where p.id = :id")
    Optional<Player> findByIdForUpdate(Long id);
}
