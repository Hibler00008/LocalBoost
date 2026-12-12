package com.localboost.chat;

import com.localboost.config.JwtService;
import java.util.List;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

@Component
public class StompAuthenticationInterceptor implements ChannelInterceptor {
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public StompAuthenticationInterceptor(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) accessor = StompHeaderAccessor.wrap(message);
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            List<String> headers = accessor.getNativeHeader("Authorization");
            if ((headers == null || headers.isEmpty()) && accessor.getUser() == null) {
                throw new MessagingException("Authentication is required");
            }
            if (headers != null && !headers.isEmpty()) {
                String value = headers.get(0);
                if (!value.startsWith("Bearer ")) throw new MessagingException("Invalid authorization header");
                try {
                    String username = jwtService.extractUsername(value.substring(7));
                    UserDetails user = userDetailsService.loadUserByUsername(username);
                    if (!jwtService.isTokenValid(value.substring(7), user)) throw new MessagingException("Invalid token");
                    accessor.setUser(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
                } catch (RuntimeException exception) {
                    throw new MessagingException("Invalid authentication token", exception);
                }
            }
        } else if (accessor.getUser() == null) {
            throw new MessagingException("Authentication is required");
        }
        if (StompCommand.SEND.equals(accessor.getCommand())
                && !"/app/messages.send".equals(accessor.getDestination())) {
            throw new MessagingException("This messaging destination is not available");
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            if (!"/user/queue/messages".equals(destination) && !"/user/queue/errors".equals(destination)) {
                throw new MessagingException("This subscription is not available");
            }
        }
        return message;
    }
}
