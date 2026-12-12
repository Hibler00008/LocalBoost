package com.localboost.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MessageRequest(
        @NotBlank String campaignId,
        @NotBlank String receiverId,
        @NotBlank @Size(max = 4000) String content) {}
