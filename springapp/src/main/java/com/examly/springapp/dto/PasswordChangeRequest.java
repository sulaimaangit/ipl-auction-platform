package com.examly.springapp.dto;

import jakarta.validation.constraints.NotBlank;

public record PasswordChangeRequest(@NotBlank String currentPassword, @StrongPassword String newPassword) {
}
