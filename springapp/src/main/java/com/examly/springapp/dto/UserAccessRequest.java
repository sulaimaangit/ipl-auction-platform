package com.examly.springapp.dto;

import com.examly.springapp.entity.Role;

import jakarta.validation.constraints.NotNull;

/** @param teamId the team a bidder bids for; ignored for other roles */
public record UserAccessRequest(@NotNull Role role, Long teamId) {
}
