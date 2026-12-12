package com.localboost.application;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApplicationController {
    private final ApplicationService applications;

    public ApplicationController(ApplicationService applications) { this.applications = applications; }

    @PostMapping("/api/campaigns/{campaignId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationView apply(Authentication authentication, @PathVariable String campaignId,
                                 @Valid @RequestBody ApplicationRequest request) {
        return applications.apply(authentication.getName(), campaignId, request);
    }

    @GetMapping("/api/influencers/applications")
    public List<ApplicationView> myApplications(Authentication authentication) {
        return applications.myApplications(authentication.getName());
    }

    @GetMapping("/api/campaigns/{campaignId}/applications")
    public List<ApplicationView> forCampaign(Authentication authentication, @PathVariable String campaignId) {
        return applications.forCampaign(authentication.getName(), campaignId);
    }

    @PutMapping("/api/applications/{id}/accept")
    public ApplicationView accept(Authentication authentication, @PathVariable String id) {
        return applications.accept(authentication.getName(), id);
    }

    @PutMapping("/api/applications/{id}/reject")
    public ApplicationView reject(Authentication authentication, @PathVariable String id) {
        return applications.reject(authentication.getName(), id);
    }
}
