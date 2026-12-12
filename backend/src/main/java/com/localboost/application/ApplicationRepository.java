package com.localboost.application;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<CampaignApplication, String> {
    boolean existsByCampaignIdAndInfluencerId(String campaignId, String influencerId);
    List<CampaignApplication> findByInfluencerIdOrderByCreatedAtDesc(String influencerId);
    List<CampaignApplication> findByInfluencerIdAndStatusOrderByUpdatedAtDesc(String influencerId, ApplicationStatus status);
    List<CampaignApplication> findByCampaignIdOrderByCreatedAtDesc(String campaignId);
    List<CampaignApplication> findByCampaignIdAndStatus(String campaignId, ApplicationStatus status);
    List<CampaignApplication> findByCampaignIdInAndStatusOrderByUpdatedAtDesc(List<String> campaignIds, ApplicationStatus status);
}
