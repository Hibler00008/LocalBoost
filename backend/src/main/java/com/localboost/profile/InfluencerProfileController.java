package com.localboost.profile;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles/influencer")
public class InfluencerProfileController {
    private final ProfileService profiles;

    public InfluencerProfileController(ProfileService profiles) { this.profiles = profiles; }

    @GetMapping
    public InfluencerProfile get(Authentication authentication) {
        return profiles.getInfluencerProfile(authentication.getName());
    }

    @PutMapping
    public InfluencerProfile update(Authentication authentication, @Valid @RequestBody InfluencerProfileRequest request) {
        return profiles.saveInfluencerProfile(authentication.getName(), request);
    }
}
