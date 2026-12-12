package com.localboost.campaign;

import com.localboost.user.User;
import com.localboost.user.UserRepository;
import com.localboost.user.UserRole;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CampaignService {
    private final CampaignRepository campaigns;
    private final UserRepository users;

    public CampaignService(CampaignRepository campaigns, UserRepository users) {
        this.campaigns = campaigns;
        this.users = users;
    }

    public Campaign create(String email, CampaignRequest request) {
        User business = requireBusiness(email);
        Instant now = Instant.now();
        Campaign campaign = new Campaign();
        campaign.setBusinessId(business.getId());
        apply(campaign, request);
        campaign.setStatus(CampaignStatus.OPEN);
        campaign.setCreatedAt(now);
        campaign.setUpdatedAt(now);
        return campaigns.save(campaign);
    }

    public List<Campaign> list(String email, String category, String location,
                               BigDecimal minimumBudget, BigDecimal maximumBudget, boolean mine) {
        User user = requireUser(email);
        if (mine && user.getRole() != UserRole.BUSINESS) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only businesses can view their campaigns");
        }
        if ((minimumBudget != null && minimumBudget.signum() < 0)
                || (maximumBudget != null && maximumBudget.signum() < 0)
                || (minimumBudget != null && maximumBudget != null && minimumBudget.compareTo(maximumBudget) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid budget range");
        }
        return campaigns.search(mine ? user.getId() : null,
                user.getRole() == UserRole.INFLUENCER ? CampaignStatus.OPEN : null,
                clean(category), clean(location), minimumBudget, maximumBudget);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Campaign get(String email, String id) {
        User user = requireUser(email);
        Campaign campaign = campaigns.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        if (user.getRole() == UserRole.INFLUENCER && campaign.getStatus() != CampaignStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found");
        }
        return campaign;
    }

    public Campaign update(String email, String id, CampaignRequest request) {
        User business = requireBusiness(email);
        Campaign campaign = campaigns.findByIdAndBusinessId(id, business.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        apply(campaign, request);
        if (request.status() != null) campaign.setStatus(request.status());
        campaign.setUpdatedAt(Instant.now());
        return campaigns.save(campaign);
    }

    public void delete(String email, String id) {
        User business = requireBusiness(email);
        Campaign campaign = campaigns.findByIdAndBusinessId(id, business.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        try {
            campaigns.delete(campaign);
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A campaign with applications or messages cannot be deleted. Close it instead.");
        }
    }

    private void apply(Campaign campaign, CampaignRequest request) {
        campaign.setTitle(request.title().trim());
        campaign.setDescription(request.description().trim());
        campaign.setCategory(request.category().trim());
        campaign.setLocation(request.location().trim());
        campaign.setBudget(request.budget());
    }

    private User requireBusiness(String email) {
        User user = requireUser(email);
        if (user.getRole() != UserRole.BUSINESS) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only businesses can manage campaigns");
        }
        return user;
    }

    private User requireUser(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
