package com.mafia.dtos;

public record AuthResponse(String token, String tokenType, UserDto user) {
}

