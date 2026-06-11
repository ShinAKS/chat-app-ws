package com.chatapp.server.repository;

import com.chatapp.server.entity.MessageEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

    Page<MessageEntity> findByChatChatIdOrderBySentAtDesc(UUID chatId, Pageable pageable);
}
