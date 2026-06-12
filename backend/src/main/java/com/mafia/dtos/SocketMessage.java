package com.mafia.dtos;

public record SocketMessage(String type, String roomCode, Object payload) {
}

