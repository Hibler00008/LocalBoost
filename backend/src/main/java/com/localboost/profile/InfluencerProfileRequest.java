package com.localboost.profile;

import jakarta.validation.constraints.*;

public record InfluencerProfileRequest(
        @Size(max = 2000) String bio,
        @NotBlank @Size(max = 120) String niche,
        @NotBlank @Size(max = 160) String location,
        @PositiveOrZero Long followers,
        @Size(max = 500) @Pattern(regexp = "^$|https?://.+", message = "Enter an http or https URL") String socialMediaUrl) {}
