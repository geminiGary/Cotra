package com.cotra.user;

import java.time.LocalDateTime;

public class User {
    private long id;
    private String username;
    private String nickname;
    private String passwordHash;
    private LocalDateTime createdAt;

    public User(long id, String username, String nickname, String passwordHash, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public long getId() {
        return this.id;
    }

    public String getUsername() {
        return this.username;
    }

    public String getNickname() {
        return this.nickname;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }
}
