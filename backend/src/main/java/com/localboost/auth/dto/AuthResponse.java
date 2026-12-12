package com.localboost.auth.dto;

public record AuthResponse(String token, UserResponse user) {}
