package com.localboost.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BusinessProfileRequest(
        @NotBlank @Size(max = 120) String businessName,
        @NotBlank @Size(max = 100) String category,
        @Size(max = 2000) String description,
        @NotBlank @Size(max = 160) String location) {}
