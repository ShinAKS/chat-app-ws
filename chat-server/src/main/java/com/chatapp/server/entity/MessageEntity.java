package com.chatapp.server.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class MessageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "message_id", updatable = false, nullable = false)
    private UUID messageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id", nullable = false)
    private ChatEntity chat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private UserEntity sender;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "sent_at", nullable = false, updatable = false)
    private Instant sentAt = Instant.now();

    protected MessageEntity() {}

    public MessageEntity(ChatEntity chat, UserEntity sender, String content) {
        this.chat    = chat;
        this.sender  = sender;
        this.content = content;
    }

    public UUID getMessageId()  { return messageId; }
    public ChatEntity getChat() { return chat; }
    public UserEntity getSender(){ return sender; }
    public String getContent()  { return content; }
    public Instant getSentAt()  { return sentAt; }
}
