package com.examly.springapp.dto;

import jakarta.validation.constraints.NotNull;

/** @param active false stops the user from logging in, and ends the logins they have */
public record ActiveRequest(@NotNull Boolean active) {
}
