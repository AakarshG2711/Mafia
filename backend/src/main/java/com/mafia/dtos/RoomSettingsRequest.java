package com.mafia.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RoomSettingsRequest(
        @Min(1) @Max(10) int mafiaCount,
        @Min(0) @Max(5) int doctorCount,
        @Min(0) @Max(5) int jesterCount,
        @Min(15) @Max(600) int dayVoteSeconds
) {
}

