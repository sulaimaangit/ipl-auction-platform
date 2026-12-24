package com.examly.springapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Everything but the username may be left out. */
public record ProfileRequest(
        @ValidUsername String username,
        @Size(max = 100) String fullName,
        @Email @Size(max = 254) String email,
        @Pattern(regexp = "|\\+?[0-9 ()-]{6,20}", message = "must be 6-20 digits, and may start with +") String phone) {

    public ProfileRequest {
        fullName = blankToNull(fullName);
        email = blankToNull(email);
        phone = blankToNull(phone);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
