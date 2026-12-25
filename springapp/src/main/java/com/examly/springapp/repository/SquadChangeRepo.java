package com.examly.springapp.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.examly.springapp.entity.SquadChange;

public interface SquadChangeRepo extends JpaRepository<SquadChange, Long> {

    @EntityGraph(attributePaths = {"player", "team"})
    Page<SquadChange> findAllByOrderByIdDesc(Pageable pageable);

    boolean existsByPlayerId(Long playerId);

    boolean existsByTeamId(Long teamId);
}
