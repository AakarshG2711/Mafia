package com.mafia.dtos;

import com.mafia.enums.GamePhase;
import com.mafia.enums.RoomStatus;
import com.mafia.enums.RoleType;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RoomStateDto(
        String code,
        RoomStatus status,
        GamePhase phase,
        int roundNumber,
        int mafiaCount,
        int doctorCount,
        int jesterCount,
        int dayVoteSeconds,
        Instant phaseEndsAt,
        String winner,
        String winReason,
        boolean host,
        Long currentPlayerId,
        RoleType currentRole,
        boolean currentPlayerAlive,
        List<PlayerDto> players,
        Map<Long, Long> votes
) {
}

