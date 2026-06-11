package com.chatapp.server.service;

import com.chatapp.server.entity.ChatEntity;
import com.chatapp.server.entity.MessageEntity;
import com.chatapp.server.entity.UserEntity;
import com.chatapp.server.repository.ChatRepository;
import com.chatapp.server.repository.MessageRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatRepository    chatRepository;
    private final UserRepository    userRepository;

    public MessageService(MessageRepository messageRepository,
                          ChatRepository chatRepository,
                          UserRepository userRepository) {
        this.messageRepository = messageRepository;
        this.chatRepository    = chatRepository;
        this.userRepository    = userRepository;
    }

    public MessageEntity save(UUID chatId, String senderId, String content) {
        ChatEntity chat = chatRepository.findById(chatId)
                .orElseThrow(() -> new IllegalArgumentException("Chat not found: " + chatId));
        UserEntity sender = userRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + senderId));
        return messageRepository.save(new MessageEntity(chat, sender, content));
    }

    @Transactional(readOnly = true)
    public Page<MessageEntity> getHistory(UUID chatId, int page, int size) {
        return messageRepository.findByChatChatIdOrderBySentAtDesc(chatId, PageRequest.of(page, size));
    }
}
