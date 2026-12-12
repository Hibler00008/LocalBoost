package com.localboost.profile;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles/business")
public class BusinessProfileController {
    private final ProfileService profiles;

    public BusinessProfileController(ProfileService profiles) { this.profiles = profiles; }

    @GetMapping
    public BusinessProfile get(Authentication authentication) {
        return profiles.getBusinessProfile(authentication.getName());
    }

    @PutMapping
    public BusinessProfile update(Authentication authentication, @Valid @RequestBody BusinessProfileRequest request) {
        return profiles.saveBusinessProfile(authentication.getName(), request);
    }
}
