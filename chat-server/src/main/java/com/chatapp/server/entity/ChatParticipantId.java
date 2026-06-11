package com.chatapp.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ChatParticipantId implements Serializable {

    @Column(name = "chat_id")
    private UUID chatId;

    @Column(name = "participant_id")
    private String participantId;

    protected ChatParticipantId() {}

    public ChatParticipantId(UUID chatId, String participantId) {
        this.chatId = chatId;
        this.participantId = participantId;
    }

    public UUID getChatId()         { return chatId; }
    public String getParticipantId(){ return participantId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChatParticipantId that)) return false;
        return Objects.equals(chatId, that.chatId) && Objects.equals(participantId, that.participantId);
    }

    @Override
    public int hashCode() { return Objects.hash(chatId, participantId); }
}
