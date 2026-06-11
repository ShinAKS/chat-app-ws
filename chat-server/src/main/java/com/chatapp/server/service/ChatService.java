package com.chatapp.server.service;

import com.chatapp.server.entity.ChatEntity;
import com.chatapp.server.entity.ChatParticipantEntity;
import com.chatapp.server.entity.UserEntity;
import com.chatapp.server.repository.ChatParticipantRepository;
import com.chatapp.server.repository.ChatRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class ChatService {

    private final ChatRepository chatRepository;
    private final ChatParticipantRepository participantRepository;
    private final UserRepository userRepository;

    public ChatService(ChatRepository chatRepository,
                       ChatParticipantRepository participantRepository,
                       UserRepository userRepository) {
        this.chatRepository    = chatRepository;
        this.participantRepository = participantRepository;
        this.userRepository    = userRepository;
    }

    /**
     * Create a new chat and add all supplied users as participants.
     * Works for both DMs (2 participants) and group chats (3+).
     */
    public ChatEntity createChat(List<String> participantIds, String name) {
        ChatEntity chat = chatRepository.save(new ChatEntity(name));

        for (String uid : participantIds) {
            UserEntity user = userRepository.findById(uid)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + uid));
            participantRepository.save(new ChatParticipantEntity(chat, user));
        }
        return chat;
    }

    /**
     * Return the existing 1-to-1 DM between two users, or create one.
     */
    public ChatEntity findOrCreateDm(String userA, String userB) {
        return chatRepository.findDirectChat(userA, userB)
                .orElseGet(() -> createChat(List.of(userA, userB), null));
    }

    /**
     * Find a named room by name, or create it.
     * If the room already exists, add the user as a participant if not already present.
     * This is the entry-point for the "join by name" flow.
     */
    public ChatEntity findOrCreateRoom(String name, String userId) {
        ChatEntity chat = chatRepository.findByName(name)
                .orElseGet(() -> createChat(List.of(userId), name));
        addParticipantIfAbsent(chat, userId);
        return chat;
    }

    /**
     * Add a participant to an existing chat only if they are not already in it.
     */
    public void addParticipantIfAbsent(ChatEntity chat, String userId) {
        if (!participantRepository.existsByIdChatIdAndIdParticipantId(chat.getChatId(), userId)) {
            UserEntity user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
            participantRepository.save(new ChatParticipantEntity(chat, user));
        }
    }

    @Transactional(readOnly = true)
    public List<ChatEntity> getChatsForUser(String userId) {
        return chatRepository.findByParticipantId(userId);
    }

    @Transactional(readOnly = true)
    public Optional<ChatEntity> findChat(UUID chatId) {
        return chatRepository.findById(chatId);
    }

    @Transactional(readOnly = true)
    public boolean isParticipant(UUID chatId, String userId) {
        return participantRepository.existsByIdChatIdAndIdParticipantId(chatId, userId);
    }

    @Transactional(readOnly = true)
    public List<String> getParticipantIds(UUID chatId) {
        return participantRepository.findByIdChatId(chatId)
                .stream()
                .map(p -> p.getId().getParticipantId())
                .toList();
    }
}
