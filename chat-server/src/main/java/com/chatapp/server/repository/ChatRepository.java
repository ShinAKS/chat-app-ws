package com.chatapp.server.repository;

import com.chatapp.server.entity.ChatEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatRepository extends JpaRepository<ChatEntity, UUID> {

    /** All chats the given user participates in. */
    @Query("""
        SELECT c FROM ChatEntity c
        WHERE EXISTS (
            SELECT 1 FROM ChatParticipantEntity cp
            WHERE cp.chat = c AND cp.id.participantId = :userId
        )
        ORDER BY c.createdAt DESC
        """)
    List<ChatEntity> findByParticipantId(@Param("userId") String userId);

    /** Find a named group room by its name (case-sensitive). */
    Optional<ChatEntity> findByName(String name);

    /**
     * Find the existing 1-to-1 DM between exactly two users.
     * Returns empty if no such chat exists yet.
     */
    @Query("""
        SELECT c FROM ChatEntity c
        WHERE (
            SELECT COUNT(cp) FROM ChatParticipantEntity cp WHERE cp.chat = c
        ) = 2
        AND EXISTS (
            SELECT 1 FROM ChatParticipantEntity cp WHERE cp.chat = c AND cp.id.participantId = :a
        )
        AND EXISTS (
            SELECT 1 FROM ChatParticipantEntity cp WHERE cp.chat = c AND cp.id.participantId = :b
        )
        """)
    Optional<ChatEntity> findDirectChat(@Param("a") String userA, @Param("b") String userB);
}
