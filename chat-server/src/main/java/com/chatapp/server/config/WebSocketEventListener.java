package com.chatapp.server.config;

import com.chatapp.server.model.ChatMessage;
import com.chatapp.server.model.MessageType;
import com.chatapp.server.service.UserSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class WebSocketEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    private final SimpMessageSendingOperations messagingTemplate;
    private final UserSessionService userSessionService;

    public WebSocketEventListener(SimpMessageSendingOperations messagingTemplate,
                                  UserSessionService userSessionService) {
        this.messagingTemplate = messagingTemplate;
        this.userSessionService = userSessionService;
    }

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        log.debug("New WebSocket connection: sessionId={}", accessor.getSessionId());
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        userSessionService.findBySessionId(sessionId).ifPresent(userSession -> {
            log.debug("User disconnected: username={}", userSession.getUsername());

            userSession.getRooms().forEach(roomId -> {
                ChatMessage leaveMessage = new ChatMessage(
                        MessageType.LEAVE,
                        userSession.getUsername() + " has left the chat",
                        userSession.getUsername(),
                        roomId
                );
                messagingTemplate.convertAndSend("/topic/room/" + roomId, leaveMessage);
            });

            userSessionService.removeSession(sessionId);
        });
    }
}
