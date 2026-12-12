package com.localboost.application;

import com.localboost.profile.InfluencerProfile;
import com.localboost.user.User;

public record InfluencerSummary(
        String id,
        String name,
        String niche,
        String location,
        Long followers,
        String socialMediaUrl) {
    public static InfluencerSummary from(User user, InfluencerProfile profile) {
        return new InfluencerSummary(user.getId(), user.getName(), profile == null ? null : profile.getNiche(),
                profile == null ? null : profile.getLocation(), profile == null ? null : profile.getFollowers(),
                profile == null ? null : profile.getSocialMediaUrl());
    }
}
