package com.chatapp.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "users")
public class UserEntity {

    /** userId == userName — the username is the identity. */
    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected UserEntity() {}

    public UserEntity(String userId) {
        this.userId = userId;
    }

    public String getUserId()       { return userId; }
    public Instant getCreatedAt()   { return createdAt; }
}
