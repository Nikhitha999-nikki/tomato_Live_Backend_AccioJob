package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "actors", indexes = @Index(name = "idx_actor_role", columnList = "role"))
public class Actor {
    @Id
    @Column(length = 36)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Actor() {}

    public Actor(String id, Role role, String passwordHash) {
        this.id = id;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public String getId() { return id; }
    public Role getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }
}
