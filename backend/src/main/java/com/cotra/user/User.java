package com.cotra.user;

import java.time.LocalDateTime;

public class User {
    private long id;
    private String username;
    private String passwordHash;
    private LocalDateTime createAt;

    public User(long id, String username, String passwordHash, LocalDateTime createAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.createAt = createAt;
    }

    public long getId() {
        return this.id;
    }

    public String getUsername() {
        return this.username;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public LocalDateTime getCreateAt() {
        return this.createAt;
    }
}
