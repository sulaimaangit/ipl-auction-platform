package com.examly.springapp.dto;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.Team;
import com.examly.springapp.entity.User;

/** Contains contact details, so it is only for the users themselves and for admins. */
public record UserResponse(Long id, String username, String fullName, String email, String phone, Role role,
        Long teamId, String teamName, boolean active) {

    public static UserResponse of(User user) {
        Team team = user.getTeam();
        return new UserResponse(user.getUserId(), user.getUsername(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole(),
                team == null ? null : team.getId(),
                team == null ? null : team.getName(),
                user.isActive());
    }
}
