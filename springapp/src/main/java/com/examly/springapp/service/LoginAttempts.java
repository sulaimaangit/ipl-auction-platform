package com.examly.springapp.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.examly.springapp.exception.TooManyLoginsException;

/**
 * Slows down password guessing: a username only gets a few failed logins per minute.
 * People who are already logged in are not affected.
 */
@Component
public class LoginAttempts {

    private record Attempts(int count, Instant forgottenAt) {
    }

    private final int maximum;
    private final Duration window;
    private final Map<String, Attempts> byUsername = new ConcurrentHashMap<>();

    public LoginAttempts(@Value("${app.login.max-failures}") int maximum,
            @Value("${app.login.failure-window}") Duration window) {
        this.maximum = maximum;
        this.window = window;
    }

    /** Call before checking the password: many attempts at the same moment are then counted too. */
    public void begin(String username) {
        Instant now = Instant.now();
        Attempts attempts = byUsername.compute(key(username), (key, earlier) ->
                earlier == null || !now.isBefore(earlier.forgottenAt())
                        ? new Attempts(1, now.plus(window))
                        : new Attempts(earlier.count() + 1, earlier.forgottenAt()));
        if (attempts.count() > maximum) {
            throw new TooManyLoginsException();
        }
    }

    public void succeeded(String username) {
        byUsername.remove(key(username));
    }

    @Scheduled(fixedRate = 60_000)
    void forgetOldAttempts() {
        Instant now = Instant.now();
        byUsername.values().removeIf(attempts -> !now.isBefore(attempts.forgottenAt()));
    }

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
