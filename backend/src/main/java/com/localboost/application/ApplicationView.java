package com.localboost.application;

import com.localboost.campaign.CampaignStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record ApplicationView(
        String id,
        String campaignId,
        String campaignTitle,
        String campaignCategory,
        String campaignLocation,
        BigDecimal campaignBudget,
        CampaignStatus campaignStatus,
        String influencerId,
        InfluencerSummary influencer,
        String proposal,
        BigDecimal offeredPrice,
        ApplicationStatus status,
        Instant createdAt,
        Instant updatedAt) {}
