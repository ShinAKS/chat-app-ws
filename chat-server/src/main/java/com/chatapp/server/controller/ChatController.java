package com.chatapp.server.controller;

import com.chatapp.server.entity.MessageEntity;
import com.chatapp.server.model.ChatMessage;
import com.chatapp.server.model.MessageType;
import com.chatapp.server.service.MessageService;
import com.chatapp.server.service.UserService;
import com.chatapp.server.service.UserSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Controller
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final SimpMessageSendingOperations messagingTemplate;
    private final UserSessionService userSessionService;
    private final UserService userService;
    private final MessageService messageService;

    public ChatController(SimpMessageSendingOperations messagingTemplate,
                          UserSessionService userSessionService,
                          UserService userService,
                          MessageService messageService) {
        this.messagingTemplate = messagingTemplate;
        this.userSessionService = userSessionService;
        this.userService = userService;
        this.messageService = messageService;
    }

    /**
     * Client sends to /app/chat.register.
     * Registers the in-memory session and upserts the user in the DB.
     */
    @MessageMapping("/chat.register")
    public void register(@Payload ChatMessage message, SimpMessageHeaderAccessor headerAccessor) {
        String username = message.getSender();
        String sessionId = headerAccessor.getSessionId();

        userSessionService.register(username, sessionId);
        headerAccessor.getSessionAttributes().put("username", username);

        // Persist user (no-op if already exists)
        userService.upsert(username);

        log.debug("Registered user: {}", username);
    }

    /**
     * Client sends to /app/chat.join/{chatId}.
     * chatId must be a valid UUID from the REST API.
     * Broadcasts a JOIN event to /topic/room/{chatId}.
     */
    @MessageMapping("/chat.join/{chatId}")
    public void joinRoom(@DestinationVariable String chatId,
                         @Payload ChatMessage message,
                         SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        userSessionService.findBySessionId(sessionId).ifPresent(us -> us.joinRoom(chatId));

        message.setType(MessageType.JOIN);
        message.setRoomId(chatId);

        log.debug("User {} joined room {}", message.getSender(), chatId);
        messagingTemplate.convertAndSend("/topic/room/" + chatId, message);
    }

    /**
     * Client sends to /app/chat.send/{chatId}.
     * Persists the message then broadcasts to /topic/room/{chatId}.
     */
    @MessageMapping("/chat.send/{chatId}")
    public void sendToRoom(@DestinationVariable String chatId,
                           @Payload ChatMessage message) {
        message.setType(MessageType.CHAT);
        message.setRoomId(chatId);

        // Persist to DB if chatId is a valid UUID
        try {
            UUID uuid = UUID.fromString(chatId);
            MessageEntity saved = messageService.save(uuid, message.getSender(), message.getContent());
            message.setMessageId(saved.getMessageId());
            message.setTimestamp(saved.getSentAt());
        } catch (IllegalArgumentException e) {
            log.warn("Could not persist message for roomId '{}': {}", chatId, e.getMessage());
        }

        log.debug("Room message: room={}, sender={}", chatId, message.getSender());
        messagingTemplate.convertAndSend("/topic/room/" + chatId, message);
    }

    /**
     * Client sends to /app/chat.private for direct messages.
     * Delivered to /user/{recipient}/queue/messages.
     */
    @MessageMapping("/chat.private")
    public void sendPrivate(@Payload ChatMessage message) {
        String recipient = message.getRecipient();
        if (recipient == null || recipient.isBlank()) {
            log.warn("Private message missing recipient, dropping");
            return;
        }

        message.setType(MessageType.CHAT);

        // Persist if chatId (roomId) is a valid UUID
        if (message.getRoomId() != null) {
            try {
                UUID uuid = UUID.fromString(message.getRoomId());
                MessageEntity saved = messageService.save(uuid, message.getSender(), message.getContent());
                message.setMessageId(saved.getMessageId());
                message.setTimestamp(saved.getSentAt());
            } catch (IllegalArgumentException e) {
                log.warn("Could not persist private message: {}", e.getMessage());
            }
        }

        messagingTemplate.convertAndSendToUser(recipient, "/queue/messages", message);
        messagingTemplate.convertAndSendToUser(message.getSender(), "/queue/messages", message);
    }
}
