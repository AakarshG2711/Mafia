package com.mafia.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mafia.dtos.SocketMessage;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Service
public class WebSocketBroadcastService {
    private final ObjectMapper objectMapper;
    private final Map<String, Set<WebSocketSession>> roomSessions = new ConcurrentHashMap<>();
    private final Map<String, String> sessionRooms = new ConcurrentHashMap<>();

    public WebSocketBroadcastService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void subscribe(String roomCode, WebSocketSession session) {
        String normalized = roomCode.trim().toUpperCase();
        roomSessions.computeIfAbsent(normalized, key -> ConcurrentHashMap.newKeySet()).add(session);
        sessionRooms.put(session.getId(), normalized);
    }

    public void remove(WebSocketSession session) {
        String roomCode = sessionRooms.remove(session.getId());
        if (roomCode == null) {
            return;
        }
        Set<WebSocketSession> sessions = roomSessions.get(roomCode);
        if (sessions != null) {
            sessions.remove(session);
        }
    }

    public void broadcast(String roomCode, String type, Object payload) {
        Set<WebSocketSession> sessions = roomSessions.get(roomCode.trim().toUpperCase());
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(new SocketMessage(type, roomCode, payload));
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (IOException ignored) {
            // A dropped socket should not fail the game action that triggered the broadcast.
        }
    }
}

