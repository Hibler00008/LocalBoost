package com.localboost.profile;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "influencer_profiles")
public class InfluencerProfile {
    @Id @GeneratedValue(strategy = GenerationType.UUID) @Column(length = 36) private String id;
    @Column(unique = true, length = 36, nullable = false) private String userId;
    @Column(length = 2000) private String bio;
    private String niche;
    private String location;
    private Long followers;
    @Column(length = 500) private String socialMediaUrl;
    private Instant createdAt;
    private Instant updatedAt;

    public InfluencerProfile() {}
    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getBio() { return bio; }
    public String getNiche() { return niche; }
    public String getLocation() { return location; }
    public Long getFollowers() { return followers; }
    public String getSocialMediaUrl() { return socialMediaUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setBio(String bio) { this.bio = bio; }
    public void setNiche(String niche) { this.niche = niche; }
    public void setLocation(String location) { this.location = location; }
    public void setFollowers(Long followers) { this.followers = followers; }
    public void setSocialMediaUrl(String socialMediaUrl) { this.socialMediaUrl = socialMediaUrl; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
