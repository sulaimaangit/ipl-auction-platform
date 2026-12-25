package com.examly.springapp.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.squad")
public record SquadLimits(int maxPlayers, int maxOverseas) {
}
