package com.localboost.application;

import com.localboost.campaign.Campaign;
import com.localboost.campaign.CampaignRepository;
import com.localboost.campaign.CampaignStatus;
import com.localboost.profile.InfluencerProfile;
import com.localboost.profile.InfluencerProfileRepository;
import com.localboost.user.User;
import com.localboost.user.UserRepository;
import com.localboost.user.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {
    private final ApplicationRepository applications;
    private final CampaignRepository campaigns;
    private final UserRepository users;
    private final InfluencerProfileRepository profiles;

    public ApplicationService(ApplicationRepository applications, CampaignRepository campaigns, UserRepository users,
                              InfluencerProfileRepository profiles) {
        this.applications = applications;
        this.campaigns = campaigns;
        this.users = users;
        this.profiles = profiles;
    }

    public ApplicationView apply(String email, String campaignId, ApplicationRequest request) {
        User influencer = requireUser(email, UserRole.INFLUENCER);
        Campaign campaign = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        if (campaign.getStatus() != CampaignStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This campaign is not accepting applications");
        }
        if (applications.existsByCampaignIdAndInfluencerId(campaignId, influencer.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this campaign");
        }
        Instant now = Instant.now();
        CampaignApplication application = new CampaignApplication();
        application.setCampaignId(campaignId);
        application.setInfluencerId(influencer.getId());
        application.setProposal(request.proposal().trim());
        application.setOfferedPrice(request.offeredPrice());
        application.setStatus(ApplicationStatus.PENDING);
        application.setCreatedAt(now);
        application.setUpdatedAt(now);
        try {
            application = applications.save(application);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this campaign");
        }
        return view(application);
    }

    public List<ApplicationView> myApplications(String email) {
        User influencer = requireUser(email, UserRole.INFLUENCER);
        return applications.findByInfluencerIdOrderByCreatedAtDesc(influencer.getId()).stream().map(this::view).toList();
    }

    public List<ApplicationView> forCampaign(String email, String campaignId) {
        User business = requireUser(email, UserRole.BUSINESS);
        campaigns.findByIdAndBusinessId(campaignId, business.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        return applications.findByCampaignIdOrderByCreatedAtDesc(campaignId).stream().map(this::view).toList();
    }

    public ApplicationView accept(String email, String applicationId) {
        return updateStatus(email, applicationId, ApplicationStatus.ACCEPTED);
    }

    public ApplicationView reject(String email, String applicationId) {
        return updateStatus(email, applicationId, ApplicationStatus.REJECTED);
    }

    private ApplicationView updateStatus(String email, String applicationId, ApplicationStatus nextStatus) {
        User business = requireUser(email, UserRole.BUSINESS);
        CampaignApplication application = applications.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        Campaign campaign = campaigns.findByIdAndBusinessId(application.getCampaignId(), business.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This application has already been reviewed");
        }
        if (nextStatus == ApplicationStatus.ACCEPTED && campaign.getStatus() != CampaignStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Applications can only be accepted for open campaigns");
        }
        application.setStatus(nextStatus);
        application.setUpdatedAt(Instant.now());
        return view(applications.save(application));
    }

    private ApplicationView view(CampaignApplication application) {
        Optional<Campaign> campaign = campaigns.findById(application.getCampaignId());
        User influencer = users.findById(application.getInfluencerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Influencer not found"));
        InfluencerProfile profile = profiles.findByUserId(influencer.getId()).orElse(null);
        Campaign c = campaign.orElse(null);
        return new ApplicationView(application.getId(), application.getCampaignId(), c == null ? null : c.getTitle(),
                c == null ? null : c.getCategory(), c == null ? null : c.getLocation(), c == null ? null : c.getBudget(),
                c == null ? null : c.getStatus(), influencer.getId(), InfluencerSummary.from(influencer, profile),
                application.getProposal(), application.getOfferedPrice(), application.getStatus(),
                application.getCreatedAt(), application.getUpdatedAt());
    }

    private User requireUser(String email, UserRole role) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() != role) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot perform this application action");
        }
        return user;
    }
}
