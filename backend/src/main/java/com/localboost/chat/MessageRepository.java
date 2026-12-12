package com.localboost.chat;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, String> {
    List<Message> findByCampaignIdOrderByCreatedAtAsc(String campaignId);
}
