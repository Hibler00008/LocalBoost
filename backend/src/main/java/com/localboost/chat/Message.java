package com.localboost.chat;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "messages")
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.UUID) @Column(length = 36) private String id;
    @Column(length = 36, nullable = false) private String campaignId;
    @Column(length = 36, nullable = false) private String senderId;
    @Column(length = 36, nullable = false) private String receiverId;
    @Column(length = 4000) private String content;
    private Instant createdAt;
    @Column(name = "is_read", nullable = false) private boolean read;

    public Message() {}
    public String getId() { return id; }
    public String getCampaignId() { return campaignId; }
    public String getSenderId() { return senderId; }
    public String getReceiverId() { return receiverId; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isRead() { return read; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public void setContent(String content) { this.content = content; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setRead(boolean read) { this.read = read; }
}
