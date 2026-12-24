package com.examly.springapp.dto;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.Team;
import com.examly.springapp.entity.User;

public record UserResponse(Long id, String username, Role role, Long teamId, String teamName) {

    public static UserResponse of(User user) {
        Team team = user.getTeam();
        return new UserResponse(user.getUserId(), user.getUsername(), user.getRole(),
                team == null ? null : team.getId(),
                team == null ? null : team.getName());
    }
}
