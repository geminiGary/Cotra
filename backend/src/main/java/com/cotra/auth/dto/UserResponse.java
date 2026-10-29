package com.cotra.auth.dto;

import java.time.LocalDateTime;

public class UserResponse {
    private long id;
    private String username;
    private String nickname;
    private LocalDateTime createdAt;

    public UserResponse(long id, String username, String nickname, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.nickname = nickname;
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

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }
}
