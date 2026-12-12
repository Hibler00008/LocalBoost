package com.localboost.chat;

import com.localboost.application.ApplicationRepository;
import com.localboost.application.ApplicationStatus;
import com.localboost.application.CampaignApplication;
import com.localboost.campaign.Campaign;
import com.localboost.campaign.CampaignRepository;
import com.localboost.user.User;
import com.localboost.user.UserRepository;
import com.localboost.user.UserRole;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MessagingService {
    private final MessageRepository messages;
    private final ApplicationRepository applications;
    private final CampaignRepository campaigns;
    private final UserRepository users;
    private final SimpMessagingTemplate broker;

    public MessagingService(MessageRepository messages, ApplicationRepository applications,
                            CampaignRepository campaigns, UserRepository users, SimpMessagingTemplate broker) {
        this.messages = messages;
        this.applications = applications;
        this.campaigns = campaigns;
        this.users = users;
        this.broker = broker;
    }

    public Message send(String email, MessageRequest request) {
        User sender = userByEmail(email);
        User receiver = users.findById(request.receiverId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation participant not found"));
        Campaign campaign = campaigns.findById(request.campaignId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
        boolean acceptedPair = applications.findByCampaignIdAndStatus(campaign.getId(), ApplicationStatus.ACCEPTED).stream()
                .anyMatch(application -> isAcceptedPair(application, campaign, sender.getId(), receiver.getId()));
        if (!acceptedPair) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Messaging is only available to accepted collaborators");
        }
        if (request.content().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content is required");
        }

        Message message = new Message();
        message.setCampaignId(campaign.getId());
        message.setSenderId(sender.getId());
        message.setReceiverId(receiver.getId());
        message.setContent(request.content().trim());
        message.setCreatedAt(Instant.now());
        message.setRead(false);
        message = messages.save(message);
        broker.convertAndSendToUser(receiver.getEmail(), "/queue/messages", message);
        broker.convertAndSendToUser(sender.getEmail(), "/queue/messages", message);
        return message;
    }

    public List<Message> conversation(String email, String campaignId, String participantId) {
        User current = userByEmail(email);
        Campaign campaign = campaigns.findById(campaignId).orElse(null);
        if (campaign == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found");
        String selectedParticipant = participantId;
        if (selectedParticipant == null || selectedParticipant.isBlank()) {
            selectedParticipant = current.getId().equals(campaign.getBusinessId()) ? null : campaign.getBusinessId();
        }
        final String otherId = selectedParticipant;
        List<CampaignApplication> accepted = applications.findByCampaignIdAndStatus(campaignId, ApplicationStatus.ACCEPTED);
        boolean permitted = accepted.stream().anyMatch(application -> {
            boolean currentParticipates = current.getId().equals(campaign.getBusinessId())
                    || current.getId().equals(application.getInfluencerId());
            boolean otherParticipates = otherId == null || (current.getId().equals(campaign.getBusinessId())
                    ? otherId.equals(application.getInfluencerId()) : otherId.equals(campaign.getBusinessId()));
            return currentParticipates && otherParticipates;
        });
        if (!permitted) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Messaging is only available to accepted collaborators");
        }
        String finalOtherId = otherId;
        List<Message> conversation = messages.findByCampaignIdOrderByCreatedAtAsc(campaignId).stream()
                .filter(message -> (message.getSenderId().equals(current.getId()) || message.getReceiverId().equals(current.getId()))
                        && (finalOtherId == null || message.getSenderId().equals(finalOtherId) || message.getReceiverId().equals(finalOtherId)))
                .toList();
        List<Message> viewed = new ArrayList<>(conversation.size());
        for (Message message : conversation) {
            if (message.getReceiverId().equals(current.getId()) && !message.isRead()) {
                message.setRead(true);
                viewed.add(messages.save(message));
            } else {
                viewed.add(message);
            }
        }
        return viewed;
    }

    public List<ConversationView> conversations(String email) {
        User current = userByEmail(email);
        List<CampaignApplication> accepted;
        if (current.getRole() == UserRole.INFLUENCER) {
            accepted = applications.findByInfluencerIdAndStatusOrderByUpdatedAtDesc(current.getId(), ApplicationStatus.ACCEPTED);
        } else if (current.getRole() == UserRole.BUSINESS) {
            List<String> campaignIds = campaigns.findByBusinessIdOrderByCreatedAtDesc(current.getId()).stream()
                    .map(Campaign::getId).toList();
            accepted = campaignIds.isEmpty() ? List.of()
                    : applications.findByCampaignIdInAndStatusOrderByUpdatedAtDesc(campaignIds, ApplicationStatus.ACCEPTED);
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot use campaign messaging");
        }

        List<ConversationView> result = new ArrayList<>();
        for (CampaignApplication application : accepted) {
            Campaign campaign = campaigns.findById(application.getCampaignId()).orElse(null);
            if (campaign == null) continue;
            String otherId = current.getId().equals(application.getInfluencerId())
                    ? campaign.getBusinessId() : application.getInfluencerId();
            User other = users.findById(otherId).orElse(null);
            if (other != null) result.add(new ConversationView(campaign.getId(), campaign.getTitle(),
                    other.getId(), other.getName(), other.getRole().name()));
        }
        return result;
    }

    private boolean isAcceptedPair(CampaignApplication application, Campaign campaign, String senderId, String receiverId) {
        String businessId = campaign.getBusinessId();
        String influencerId = application.getInfluencerId();
        return (senderId.equals(businessId) && receiverId.equals(influencerId))
                || (senderId.equals(influencerId) && receiverId.equals(businessId));
    }

    private User userByEmail(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
