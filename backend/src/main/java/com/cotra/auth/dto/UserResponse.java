package com.cotra.auth.dto;

public class UserResponse {
    private long id;

    public UserResponse(long id) {
        this.id = id;
    }

    public long getId() {
        return this.id;
    }
}
