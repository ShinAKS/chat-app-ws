package com.chatapp.server.model;

import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UserSession {

    private final String username;
    private final String sessionId;
    private final Set<String> rooms = ConcurrentHashMap.newKeySet();
    private final Instant connectedAt;

    public UserSession(String username, String sessionId) {
        this.username = username;
        this.sessionId = sessionId;
        this.connectedAt = Instant.now();
    }

    public String getUsername() { return username; }
    public String getSessionId() { return sessionId; }
    public Set<String> getRooms() { return rooms; }
    public Instant getConnectedAt() { return connectedAt; }

    public void joinRoom(String roomId) { rooms.add(roomId); }
    public void leaveRoom(String roomId) { rooms.remove(roomId); }
}
