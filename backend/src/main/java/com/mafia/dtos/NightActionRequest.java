package com.mafia.dtos;

import jakarta.validation.constraints.NotNull;

public record NightActionRequest(@NotNull Long targetPlayerId) {
}

