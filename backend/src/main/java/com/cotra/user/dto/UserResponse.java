package com.cotra.user.dto;

import java.time.LocalDateTime;

import com.cotra.user.User;

public class UserResponse {
    private long id;
    private String username;
    private String nickname;
    private LocalDateTime createdAt;

    public UserResponse(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.nickname = user.getNickname();
        this.createdAt = user.getCreatedAt();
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
