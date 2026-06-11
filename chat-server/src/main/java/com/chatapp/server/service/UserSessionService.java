package com.chatapp.server.service;

import com.chatapp.server.model.UserSession;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserSessionService {

    // sessionId -> UserSession
    private final ConcurrentHashMap<String, UserSession> sessionMap = new ConcurrentHashMap<>();
    // username -> sessionId  (one session per username; last-connect wins)
    private final ConcurrentHashMap<String, String> usernameIndex = new ConcurrentHashMap<>();

    public UserSession register(String username, String sessionId) {
        UserSession session = new UserSession(username, sessionId);
        sessionMap.put(sessionId, session);
        usernameIndex.put(username, sessionId);
        return session;
    }

    public Optional<UserSession> findBySessionId(String sessionId) {
        return Optional.ofNullable(sessionMap.get(sessionId));
    }

    public Optional<UserSession> findByUsername(String username) {
        return Optional.ofNullable(usernameIndex.get(username))
                       .flatMap(sid -> Optional.ofNullable(sessionMap.get(sid)));
    }

    public void removeSession(String sessionId) {
        UserSession session = sessionMap.remove(sessionId);
        if (session != null) {
            usernameIndex.remove(session.getUsername(), sessionId);
        }
    }

    public Collection<UserSession> getAllSessions() {
        return sessionMap.values();
    }

    public boolean isUserOnline(String username) {
        return findByUsername(username).isPresent();
    }
}
