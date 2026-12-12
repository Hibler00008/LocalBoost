package com.localboost.auth.dto;

import java.time.Instant;
import com.localboost.user.User;
import com.localboost.user.UserRole;

public record UserResponse(String id, String name, String email, UserRole role, Instant createdAt) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}
