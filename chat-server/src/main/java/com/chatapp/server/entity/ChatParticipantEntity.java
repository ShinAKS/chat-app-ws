package com.chatapp.server.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "chat_participants")
public class ChatParticipantEntity {

    @EmbeddedId
    private ChatParticipantId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("chatId")
    @JoinColumn(name = "chat_id")
    private ChatEntity chat;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("participantId")
    @JoinColumn(name = "participant_id")
    private UserEntity user;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt = Instant.now();

    protected ChatParticipantEntity() {}

    public ChatParticipantEntity(ChatEntity chat, UserEntity user) {
        this.chat = chat;
        this.user = user;
        this.id   = new ChatParticipantId(chat.getChatId(), user.getUserId());
    }

    public ChatParticipantId getId() { return id; }
    public ChatEntity getChat()      { return chat; }
    public UserEntity getUser()      { return user; }
    public Instant getJoinedAt()     { return joinedAt; }
}
