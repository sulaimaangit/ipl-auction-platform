package com.examly.springapp.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull
        @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                message = "must be 3-50 letters, digits, dots, dashes or underscores")
        String username,

        @NotNull
        @Size(min = 8, max = 72, message = "must be 8-72 characters")
        @Pattern(regexp = "(?s)(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).*",
                message = "needs an uppercase letter, a lowercase letter, a digit and a special character")
        String password) {
}
