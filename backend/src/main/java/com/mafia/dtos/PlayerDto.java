package com.mafia.dtos;

import com.mafia.entities.Player;
import com.mafia.enums.RoleType;

public record PlayerDto(Long id, Long userId, String name, RoleType role, boolean alive, boolean host) {
    public static PlayerDto from(Player player, boolean revealRole, boolean host) {
        return new PlayerDto(
                player.getId(),
                player.getUser().getId(),
                player.getUser().getName(),
                revealRole ? player.getRole() : null,
                player.isAlive(),
                host
        );
    }
}

