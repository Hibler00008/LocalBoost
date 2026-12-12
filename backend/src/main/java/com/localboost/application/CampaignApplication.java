package com.localboost.application;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "campaign_applications", uniqueConstraints = @UniqueConstraint(columnNames = {"campaign_id", "influencer_id"}))
public class CampaignApplication {
    @Id @GeneratedValue(strategy = GenerationType.UUID) @Column(length = 36) private String id;
    @Column(length = 36, nullable = false) private String campaignId;
    @Column(length = 36, nullable = false) private String influencerId;
    @Column(length = 3000) private String proposal;
    @Column(precision = 12, scale = 2) private BigDecimal offeredPrice;
    @Enumerated(EnumType.STRING) @Column(length = 20, nullable = false) private ApplicationStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    @Version private long version;

    public CampaignApplication() {}
    public String getId() { return id; }
    public String getCampaignId() { return campaignId; }
    public String getInfluencerId() { return influencerId; }
    public String getProposal() { return proposal; }
    public BigDecimal getOfferedPrice() { return offeredPrice; }
    public ApplicationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public void setInfluencerId(String influencerId) { this.influencerId = influencerId; }
    public void setProposal(String proposal) { this.proposal = proposal; }
    public void setOfferedPrice(BigDecimal offeredPrice) { this.offeredPrice = offeredPrice; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
