package com.careweave.websocket;

import com.careweave.repository.FamilyMemberRepository;
import com.careweave.security.CareWeaveUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern FAMILY_TOPIC_PATTERN = Pattern.compile("^/topic/family/(\\d+)(/.*)?$");
    private final FamilyMemberRepository familyMemberRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command) || StompCommand.SUBSCRIBE.equals(command) || StompCommand.SEND.equals(command)) {
            Principal userPrincipal = accessor.getUser();
            if (!(userPrincipal instanceof Authentication auth) || !(auth.getPrincipal() instanceof CareWeaveUserDetails details)) {
                throw new AccessDeniedException("Unauthenticated WebSocket access is not permitted.");
            }

            if (StompCommand.SUBSCRIBE.equals(command)) {
                String destination = accessor.getDestination();
                if (destination != null) {
                    Matcher matcher = FAMILY_TOPIC_PATTERN.matcher(destination);
                    if (matcher.matches()) {
                        Long familyId = Long.parseLong(matcher.group(1));
                        boolean isMember = familyMemberRepository.existsByFamilyIdAndUserIdAndActiveTrue(familyId, details.getUserId());
                        if (!isMember) {
                            log.warn("Blocked unauthorized STOMP subscription by user {} to family {}", details.getUserId(), familyId);
                            throw new AccessDeniedException("Forbidden: You are not a member of this family workspace.");
                        }
                    }
                }
            }
        }
        return message;
    }
}
