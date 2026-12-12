package com.localboost.profile;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "business_profiles")
public class BusinessProfile {
    @Id @GeneratedValue(strategy = GenerationType.UUID) @Column(length = 36) private String id;
    @Column(unique = true, length = 36, nullable = false) private String userId;
    private String businessName;
    private String category;
    @Column(length = 2000) private String description;
    private String location;
    private Instant createdAt;
    private Instant updatedAt;

    public BusinessProfile() {}
    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getBusinessName() { return businessName; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public void setCategory(String category) { this.category = category; }
    public void setDescription(String description) { this.description = description; }
    public void setLocation(String location) { this.location = location; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
