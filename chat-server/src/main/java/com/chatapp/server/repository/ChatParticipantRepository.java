package com.chatapp.server.repository;

import com.chatapp.server.entity.ChatParticipantEntity;
import com.chatapp.server.entity.ChatParticipantId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatParticipantRepository extends JpaRepository<ChatParticipantEntity, ChatParticipantId> {

    List<ChatParticipantEntity> findByIdChatId(UUID chatId);

    boolean existsByIdChatIdAndIdParticipantId(UUID chatId, String participantId);
}
