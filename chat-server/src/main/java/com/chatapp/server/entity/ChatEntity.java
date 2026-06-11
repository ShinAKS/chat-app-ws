package com.chatapp.server.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "chats")
public class ChatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "chat_id", updatable = false, nullable = false)
    private UUID chatId;

    /** Null for 1-to-1 DMs, set for named group chats. */
    @Column(name = "name")
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "chat", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChatParticipantEntity> participants = new ArrayList<>();

    protected ChatEntity() {}

    public ChatEntity(String name) {
        this.name = name;
    }

    public UUID getChatId()                             { return chatId; }
    public String getName()                             { return name; }
    public Instant getCreatedAt()                       { return createdAt; }
    public List<ChatParticipantEntity> getParticipants(){ return participants; }

    public void setName(String name) { this.name = name; }
}
