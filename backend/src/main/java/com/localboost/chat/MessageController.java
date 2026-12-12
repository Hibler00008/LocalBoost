package com.localboost.chat;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessagingService messaging;

    public MessageController(MessagingService messaging) { this.messaging = messaging; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Message send(Authentication authentication, @Valid @RequestBody MessageRequest request) {
        return messaging.send(authentication.getName(), request);
    }

    @GetMapping("/campaign/{campaignId}")
    public List<Message> conversation(Authentication authentication, @PathVariable String campaignId,
                                      @RequestParam(required = false) String participantId) {
        return messaging.conversation(authentication.getName(), campaignId, participantId);
    }

    @GetMapping("/conversations")
    public List<ConversationView> conversations(Authentication authentication) {
        return messaging.conversations(authentication.getName());
    }

    @MessageMapping("/messages.send")
    public void sendOverWebSocket(Authentication authentication, @Valid @Payload MessageRequest request) {
        messaging.send(authentication.getName(), request);
    }

    @MessageExceptionHandler
    @SendToUser("/queue/errors")
    public String handleMessagingError(Exception exception) {
        if (exception instanceof ResponseStatusException responseStatus) return responseStatus.getReason();
        return "Message could not be sent";
    }
}
