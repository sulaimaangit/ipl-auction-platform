package com.examly.springapp.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.examly.springapp.entity.SquadChange;

public record SquadChangesResponse(List<Item> items, int page, int totalPages) {

    public record Item(Long id, SquadChange.Type type, String playerName, String category, String teamName,
            BigDecimal price, Instant happenedAt) {

        public static Item of(SquadChange change) {
            return new Item(change.getId(), change.getType(), change.getPlayer().getName(),
                    change.getPlayer().getCategory(), change.getTeam().getName(), change.getPrice(),
                    change.getHappenedAt());
        }
    }
}
