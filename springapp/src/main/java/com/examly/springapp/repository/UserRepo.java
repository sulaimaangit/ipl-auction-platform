package com.examly.springapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.User;

import jakarta.persistence.LockModeType;

public interface UserRepo extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndUserIdNot(String username, Long userId);

    boolean existsByRole(Role role);

    /** Locked, so that two admins cannot remove each other at the same moment and leave none. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.role = ADMIN and u.active order by u.userId")
    List<User> findActiveAdminsForUpdate();

    @EntityGraph(attributePaths = "team")
    List<User> findAllByOrderByUsername();
}
