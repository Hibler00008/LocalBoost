package com.localboost.campaign;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "campaigns")
public class Campaign {
    @Id @GeneratedValue(strategy = GenerationType.UUID) @Column(length = 36) private String id;
    @Column(length = 36, nullable = false) private String businessId;
    private String title;
    @Column(length = 4000) private String description;
    private String category;
    private String location;
    @Column(precision = 12, scale = 2) private BigDecimal budget;
    @Enumerated(EnumType.STRING) @Column(length = 20, nullable = false) private CampaignStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Campaign() {}
    public String getId() { return id; }
    public String getBusinessId() { return businessId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getLocation() { return location; }
    public BigDecimal getBudget() { return budget; }
    public CampaignStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setBusinessId(String businessId) { this.businessId = businessId; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setCategory(String category) { this.category = category; }
    public void setLocation(String location) { this.location = location; }
    public void setBudget(BigDecimal budget) { this.budget = budget; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
