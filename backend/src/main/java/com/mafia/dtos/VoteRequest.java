package com.mafia.dtos;

import jakarta.validation.constraints.NotNull;

public record VoteRequest(@NotNull Long targetPlayerId) {
}

