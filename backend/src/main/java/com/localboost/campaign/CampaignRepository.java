package com.localboost.campaign;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampaignRepository extends JpaRepository<Campaign, String> {
    Optional<Campaign> findByIdAndBusinessId(String id, String businessId);
    List<Campaign> findByBusinessIdOrderByCreatedAtDesc(String businessId);
    @org.springframework.data.jpa.repository.Query("""
            select c from Campaign c
            where (:businessId is null or c.businessId = :businessId)
              and (:status is null or c.status = :status)
              and (:category is null or lower(c.category) = lower(:category))
              and (:location is null or locate(lower(:location), lower(c.location)) > 0)
              and (:minimumBudget is null or c.budget >= :minimumBudget)
              and (:maximumBudget is null or c.budget <= :maximumBudget)
            order by c.createdAt desc
            """)
    List<Campaign> search(String businessId, CampaignStatus status, String category, String location,
                          java.math.BigDecimal minimumBudget, java.math.BigDecimal maximumBudget);
}
