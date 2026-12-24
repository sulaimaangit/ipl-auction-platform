package com.examly.springapp.dto;

public record LoginResponse(String token, UserResponse user) {
}
