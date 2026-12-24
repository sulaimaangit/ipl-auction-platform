package com.examly.springapp.configuration;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.auction")
public record AuctionProperties(Duration duration, Duration bidExtension, BigDecimal minIncrement) {
}
