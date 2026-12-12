package com.localboost.campaign;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/campaigns")
public class CampaignController {
    private final CampaignService campaigns;

    public CampaignController(CampaignService campaigns) { this.campaigns = campaigns; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Campaign create(Authentication authentication, @Valid @RequestBody CampaignRequest request) {
        return campaigns.create(authentication.getName(), request);
    }

    @GetMapping
    public List<Campaign> list(Authentication authentication,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) String location,
                               @RequestParam(required = false) BigDecimal minimumBudget,
                               @RequestParam(required = false) BigDecimal maximumBudget,
                               @RequestParam(defaultValue = "false") boolean mine) {
        return campaigns.list(authentication.getName(), category, location,
                minimumBudget, maximumBudget, mine);
    }

    @GetMapping("/{id}")
    public Campaign get(Authentication authentication, @PathVariable String id) {
        return campaigns.get(authentication.getName(), id);
    }

    @PutMapping("/{id}")
    public Campaign update(Authentication authentication, @PathVariable String id,
                           @Valid @RequestBody CampaignRequest request) {
        return campaigns.update(authentication.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable String id) {
        campaigns.delete(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
