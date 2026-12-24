package com.examly.springapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.User;

public interface UserRepo extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndUserIdNot(String username, Long userId);

    boolean existsByRole(Role role);

    long countByRole(Role role);

    @EntityGraph(attributePaths = "team")
    List<User> findAllByOrderByUsername();
}
