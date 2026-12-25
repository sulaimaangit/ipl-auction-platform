package com.examly.springapp.dto;

public record NewPasswordRequest(@StrongPassword String newPassword) {
}
