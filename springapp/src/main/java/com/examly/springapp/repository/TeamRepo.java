package com.examly.springapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.examly.springapp.dto.TeamResponse;
import com.examly.springapp.entity.Team;

import jakarta.persistence.LockModeType;

public interface TeamRepo extends JpaRepository<Team, Long> {

    String SUMMARY = """
            select new com.examly.springapp.dto.TeamResponse(
                t.id, t.name, t.maximumBudget, coalesce(sum(p.soldPrice), 0), count(p),
                sum(case when p.overseas = true then 1 else 0 end))
            from Team t left join Player p on p.team = t
            """;

    @Query(SUMMARY + " group by t.id, t.name, t.maximumBudget order by t.name, t.id")
    List<TeamResponse> findSummaries();

    @Query(SUMMARY + " where t.id = :id group by t.id, t.name, t.maximumBudget")
    Optional<TeamResponse> findSummary(Long id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Locks the team so that two purchases cannot spend the same budget. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Team t where t.id = :id")
    Optional<Team> findByIdForUpdate(Long id);

    /** Always in the same order, so that two of these at once cannot block each other forever. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Team t order by t.id")
    List<Team> findAllForUpdate();
}
