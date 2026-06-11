package com.chatapp.server.controller;

import com.chatapp.server.entity.ChatEntity;
import com.chatapp.server.entity.MessageEntity;
import com.chatapp.server.service.ChatService;
import com.chatapp.server.service.MessageService;
import com.chatapp.server.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ChatRestController {

    private final UserService userService;
    private final ChatService chatService;
    private final MessageService messageService;

    public ChatRestController(UserService userService,
                               ChatService chatService,
                               MessageService messageService) {
        this.userService    = userService;
        this.chatService    = chatService;
        this.messageService = messageService;
    }

    // ── Users ────────────────────────────────────────────────────────────────

    /** Register (upsert) a user. Called by the client on first login. */
    @PostMapping("/users")
    public ResponseEntity<UserResponse> registerUser(@RequestBody UserRequest req) {
        userService.upsert(req.userId());
        return ResponseEntity.ok(new UserResponse(req.userId()));
    }

    // ── Chats ─────────────────────────────────────────────────────────────────

    /** List all chats the user participates in. */
    @GetMapping("/chats")
    public ResponseEntity<List<ChatResponse>> listChats(@RequestParam String userId) {
        List<ChatResponse> result = chatService.getChatsForUser(userId)
                .stream()
                .map(c -> toResponse(c))
                .toList();
        return ResponseEntity.ok(result);
    }

    /**
     * Find a named room by name (or create it) and add the requesting user as a participant.
     * This is the primary entry-point when a user clicks "Join" in the sidebar.
     * Returns the chatId that the client uses for all subsequent STOMP and REST calls.
     */
    @PostMapping("/chats/room")
    public ResponseEntity<ChatResponse> joinOrCreateRoom(@RequestBody JoinRoomRequest req) {
        userService.upsert(req.userId());
        ChatEntity chat = chatService.findOrCreateRoom(req.name(), req.userId());
        return ResponseEntity.ok(toResponse(chat));
    }

    /** Create a group chat (2 participants = DM, 3+ = group). */
    @PostMapping("/chats")
    public ResponseEntity<ChatResponse> createChat(@RequestBody CreateChatRequest req) {
        // Ensure all participants exist
        req.participantIds().forEach(userService::upsert);
        ChatEntity chat = chatService.createChat(req.participantIds(), req.name());
        return ResponseEntity.ok(toResponse(chat));
    }

    /** Find or create a 1-to-1 DM between two users. */
    @PostMapping("/chats/dm")
    public ResponseEntity<ChatResponse> getOrCreateDm(@RequestBody DmRequest req) {
        userService.upsert(req.userA());
        userService.upsert(req.userB());
        ChatEntity chat = chatService.findOrCreateDm(req.userA(), req.userB());
        return ResponseEntity.ok(toResponse(chat));
    }

    /** Get participants of a chat. */
    @GetMapping("/chats/{chatId}/participants")
    public ResponseEntity<List<String>> getParticipants(@PathVariable UUID chatId) {
        return ResponseEntity.ok(chatService.getParticipantIds(chatId));
    }

    // ── Messages ──────────────────────────────────────────────────────────────

    /** Paginated message history for a chat (newest first). */
    @GetMapping("/chats/{chatId}/messages")
    public ResponseEntity<PageResponse<MessageResponse>> getMessages(
            @PathVariable UUID chatId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "50") int size) {

        Page<MessageEntity> result = messageService.getHistory(chatId, page, size);
        List<MessageResponse> content = result.getContent().stream()
                .map(m -> new MessageResponse(
                        m.getMessageId(),
                        m.getChat().getChatId(),
                        m.getSender().getUserId(),
                        m.getContent(),
                        m.getSentAt()))
                .toList();
        return ResponseEntity.ok(new PageResponse<>(content, result.getTotalElements(), page, size));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private ChatResponse toResponse(ChatEntity c) {
        return new ChatResponse(
                c.getChatId(),
                c.getName(),
                chatService.getParticipantIds(c.getChatId()),
                c.getCreatedAt());
    }

    // ── DTOs ──────────────────────────────────────────────────────────────────

    record UserRequest(String userId) {}
    record UserResponse(String userId) {}

    record JoinRoomRequest(String name, String userId) {}
    record CreateChatRequest(List<String> participantIds, String name) {}
    record DmRequest(String userA, String userB) {}

    record ChatResponse(UUID chatId, String name, List<String> participantIds, Instant createdAt) {}

    record MessageResponse(UUID messageId, UUID chatId, String senderId,
                           String content, Instant sentAt) {}

    record PageResponse<T>(List<T> content, long totalElements, int page, int size) {}
}
