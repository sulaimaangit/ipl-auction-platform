package com.examly.springapp.dto;

public record RegisterRequest(@ValidUsername String username, @StrongPassword String password) {
}
