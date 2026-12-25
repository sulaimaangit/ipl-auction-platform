package com.examly.springapp.dto;

import java.math.BigDecimal;

import com.examly.springapp.entity.Player;
import com.examly.springapp.entity.Team;

public record PlayerResponse(Long id, String name, Integer age, String category, BigDecimal biddingPrice,
        boolean overseas, boolean sold, BigDecimal soldPrice, Long teamId, String teamName) {

    public static PlayerResponse of(Player player) {
        Team team = player.getTeam();
        return new PlayerResponse(player.getId(), player.getName(), player.getAge(), player.getCategory(),
                player.getBiddingPrice(), player.isOverseas(), player.isSold(), player.getSoldPrice(),
                team == null ? null : team.getId(),
                team == null ? null : team.getName());
    }
}
