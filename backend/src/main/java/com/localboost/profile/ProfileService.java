package com.localboost.profile;

import com.localboost.user.User;
import com.localboost.user.UserRepository;
import com.localboost.user.UserRole;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {
    private final UserRepository users;
    private final BusinessProfileRepository businessProfiles;
    private final InfluencerProfileRepository influencerProfiles;

    public ProfileService(UserRepository users, BusinessProfileRepository businessProfiles,
                          InfluencerProfileRepository influencerProfiles) {
        this.users = users;
        this.businessProfiles = businessProfiles;
        this.influencerProfiles = influencerProfiles;
    }

    public BusinessProfile getBusinessProfile(String email) {
        User user = requireUser(email, UserRole.BUSINESS);
        return businessProfiles.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Business profile not found"));
    }

    public BusinessProfile saveBusinessProfile(String email, BusinessProfileRequest request) {
        User user = requireUser(email, UserRole.BUSINESS);
        Instant now = Instant.now();
        BusinessProfile profile = businessProfiles.findByUserId(user.getId()).orElseGet(BusinessProfile::new);
        if (profile.getCreatedAt() == null) profile.setCreatedAt(now);
        profile.setUserId(user.getId());
        profile.setBusinessName(request.businessName().trim());
        profile.setCategory(request.category().trim());
        profile.setDescription(trimToNull(request.description()));
        profile.setLocation(request.location().trim());
        profile.setUpdatedAt(now);
        return businessProfiles.save(profile);
    }

    public InfluencerProfile getInfluencerProfile(String email) {
        User user = requireUser(email, UserRole.INFLUENCER);
        return influencerProfiles.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Influencer profile not found"));
    }

    public InfluencerProfile saveInfluencerProfile(String email, InfluencerProfileRequest request) {
        User user = requireUser(email, UserRole.INFLUENCER);
        Instant now = Instant.now();
        InfluencerProfile profile = influencerProfiles.findByUserId(user.getId()).orElseGet(InfluencerProfile::new);
        if (profile.getCreatedAt() == null) profile.setCreatedAt(now);
        profile.setUserId(user.getId());
        profile.setBio(trimToNull(request.bio()));
        profile.setNiche(request.niche().trim());
        profile.setLocation(request.location().trim());
        profile.setFollowers(request.followers());
        profile.setSocialMediaUrl(trimToNull(request.socialMediaUrl()));
        profile.setUpdatedAt(now);
        return influencerProfiles.save(profile);
    }

    private User requireUser(String email, UserRole expectedRole) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() != expectedRole) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this profile");
        }
        return user;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
