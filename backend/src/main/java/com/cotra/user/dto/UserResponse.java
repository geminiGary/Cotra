package com.cotra.user.dto;

import java.time.LocalDateTime;

import com.cotra.user.User;

public record UserResponse(
        long id,
        String username,
        String nickname,
        LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getCreatedAt()
        );
    }
}