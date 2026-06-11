package com.chatapp.server.controller;

import com.chatapp.server.model.UserSession;
import com.chatapp.server.service.UserSessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserSessionService userSessionService;

    public UserController(UserSessionService userSessionService) {
        this.userSessionService = userSessionService;
    }

    @GetMapping("/online")
    public ResponseEntity<List<Map<String, Object>>> getOnlineUsers() {
        List<Map<String, Object>> users = userSessionService.getAllSessions().stream()
                .map(us -> Map.<String, Object>of(
                        "username", us.getUsername(),
                        "rooms", us.getRooms(),
                        "connectedAt", us.getConnectedAt()
                ))
                .toList();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{username}/status")
    public ResponseEntity<Map<String, Object>> getUserStatus(@PathVariable String username) {
        boolean online = userSessionService.isUserOnline(username);
        return ResponseEntity.ok(Map.of("username", username, "online", online));
    }
}
