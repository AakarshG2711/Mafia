package com.mafia.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mafia.security.CustomUserDetailsService;
import com.mafia.security.JwtService;
import com.mafia.services.WebSocketBroadcastService;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class GameWebSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper objectMapper;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final WebSocketBroadcastService broadcastService;

    public GameWebSocketHandler(
            ObjectMapper objectMapper,
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            WebSocketBroadcastService broadcastService
    ) {
        this.objectMapper = objectMapper;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.broadcastService = broadcastService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = queryParams(session.getUri()).get("token");
        if (token == null || !isValid(token)) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Invalid token"));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode json = objectMapper.readTree(message.getPayload());
        if ("SUBSCRIBE".equals(json.path("type").asText()) && json.hasNonNull("roomCode")) {
            broadcastService.subscribe(json.path("roomCode").asText(), session);
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(Map.of("type", "SUBSCRIBED"))));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broadcastService.remove(session);
    }

    private boolean isValid(String token) {
        try {
            String email = jwtService.extractUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            return jwtService.isTokenValid(token, userDetails);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private Map<String, String> queryParams(URI uri) {
        if (uri == null || uri.getQuery() == null || uri.getQuery().isBlank()) {
            return Map.of();
        }
        return Arrays.stream(uri.getQuery().split("&"))
                .map(part -> part.split("=", 2))
                .filter(parts -> parts.length == 2)
                .collect(Collectors.toMap(parts -> parts[0], parts -> parts[1], (left, right) -> right));
    }
}

