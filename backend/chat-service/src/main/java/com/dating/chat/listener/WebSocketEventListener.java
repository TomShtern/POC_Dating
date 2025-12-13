package com.dating.chat.listener;

import com.dating.chat.security.StompPrincipal;
import com.dating.chat.service.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

/**
 * WebSocket Event Listener
 *
 * Handles WebSocket lifecycle events (connect, disconnect, subscribe).
 * Integrates with PresenceService for online/offline tracking.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final PresenceService presenceService;
    private static final String UNKNOWN = "unknown";

    /**
     * Handle WebSocket connection event.
     */
    @EventListener
    @SuppressWarnings("null")
    public void handleWebSocketConnectListener(@NonNull SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String userId = UNKNOWN;
        String username = UNKNOWN;
        String sessionId = accessor.getSessionId();

        if (sessionId == null) {
            log.warn("WebSocket connect event with null sessionId");
            return;
        }

        var user = accessor.getUser();
        if (user instanceof StompPrincipal principal) {
            userId = principal.userId();
            username = principal.username();
        } else if (user != null) {
            userId = user.getName();
        }

        log.info("WebSocket connected: userId={}, sessionId={}", userId, sessionId);

        // Track user as online in Redis
        @SuppressWarnings("null")
        boolean wasOffline = presenceService.setOnline(userId, sessionId, username);
        if (wasOffline) {
            log.info("User came online: userId={}", userId);
        }
    }

    /**
     * Handle WebSocket disconnection event.
     */
    @EventListener
    @SuppressWarnings("null")
    public void handleWebSocketDisconnectListener(@NonNull SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String userId = UNKNOWN;
        String sessionId = accessor.getSessionId();

        if (sessionId == null) {
            log.warn("WebSocket disconnect event with null sessionId");
            return;
        }

        var user = accessor.getUser();
        if (user instanceof StompPrincipal principal) {
            userId = principal.userId();
        } else if (user != null) {
            userId = user.getName();
        }

        // Track user as offline in Redis
        boolean fullyOffline = presenceService.setOffline(userId, sessionId);

        if (fullyOffline) {
            log.info("User went offline: userId={}", userId);
        } else {
            log.debug("Session removed, user still online: userId={}, sessions={}",
                    userId, presenceService.getSessionCount(userId));
        }
    }

    /**
     * Handle subscription event.
     */
    @EventListener
    public void handleSubscribe(@NonNull SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        var user = accessor.getUser();
        String userId = user != null ? user.getName() : UNKNOWN;
        String destination = accessor.getDestination();

        log.debug("WebSocket subscribe: userId={}, destination={}", userId, destination);
    }

    /**
     * Handle unsubscription event.
     */
    @EventListener
    public void handleUnsubscribe(@NonNull SessionUnsubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        var user = accessor.getUser();
        String userId = user != null ? user.getName() : UNKNOWN;
        String subscriptionId = accessor.getSubscriptionId();

        log.debug("WebSocket unsubscribe: userId={}, subscriptionId={}", userId, subscriptionId);
    }
}
