package com.cotra.trip.dto;

import java.time.LocalDateTime;

public record TripMemberResponse(
        long userId,
        String username,
        String nickname,
        String role,
        LocalDateTime joinedAt) {
}