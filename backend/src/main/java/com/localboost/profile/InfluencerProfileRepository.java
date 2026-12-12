package com.localboost.profile;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InfluencerProfileRepository extends JpaRepository<InfluencerProfile, String> {
    Optional<InfluencerProfile> findByUserId(String userId);
}
