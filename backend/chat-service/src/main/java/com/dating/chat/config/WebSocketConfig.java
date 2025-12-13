package com.dating.chat.config;

import com.dating.chat.security.RateLimitingInterceptor;
import com.dating.chat.security.WebSocketAuthInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket Configuration
 *
 * Configures WebSocket endpoints and message broker for real-time chat.
 * Supports both simple broker (development) and RabbitMQ STOMP relay (production).
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthInterceptor webSocketAuthInterceptor;
    private final RateLimitingInterceptor rateLimitingInterceptor;

    @Value("${app.websocket.allowed-origins:http://localhost:8090,http://localhost:3000}")
    private String allowedOrigins;

    @Value("${app.websocket.broker-type:simple}")
    private String brokerType;

    @Value("${spring.rabbitmq.host:localhost}")
    private String rabbitHost;

    @Value("${app.rabbitmq.stomp-port:61613}")
    private int rabbitStompPort;

    @Value("${spring.rabbitmq.username:guest}")
    private String rabbitUser;

    @Value("${spring.rabbitmq.password:guest}")
    private String rabbitPassword;

    /**
     * Register STOMP endpoints that clients connect to.
     */
    @Override
    @SuppressWarnings("null")
    public void registerStompEndpoints(@NonNull StompEndpointRegistry registry) {
        String[] originsArray = allowedOrigins.split(",");
        String[] origins = java.util.Arrays.stream(originsArray)
                .map(String::trim)
                .toArray(String[]::new);

        // Main WebSocket endpoint with SockJS fallback
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(origins)
                .withSockJS();

        // Pure WebSocket endpoint without SockJS (for native clients)
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(origins);
    }

    /**
     * Configure the message broker.
     * Supports both simple broker and RabbitMQ STOMP relay.
     */
    @Override
    public void configureMessageBroker(@NonNull MessageBrokerRegistry registry) {
        if ("stomp".equalsIgnoreCase(brokerType)) {
            configureStompBrokerRelay(registry);
        } else {
            configureSimpleBroker(registry);
        }

        // Prefix for messages FROM client TO server
        String appPrefix = "/app";
        registry.setApplicationDestinationPrefixes(appPrefix);

        // Prefix for user-specific messages
        String userPrefix = "/user";
        registry.setUserDestinationPrefix(userPrefix);
    }

    /**
     * Configure simple in-memory broker (development).
     */
    private void configureSimpleBroker(MessageBrokerRegistry registry) {
        log.info("Configuring simple in-memory message broker");
        registry.enableSimpleBroker("/topic", "/queue");
    }

    /**
     * Configure RabbitMQ STOMP broker relay (production).
     * Enables horizontal scaling across multiple service instances.
     */
    @SuppressWarnings("null")
    private void configureStompBrokerRelay(@NonNull MessageBrokerRegistry registry) {
        log.info("Configuring RabbitMQ STOMP broker relay: {}:{}", rabbitHost, rabbitStompPort);
        String host = rabbitHost;
        String clientLogin = rabbitUser;
        String clientPasscode = rabbitPassword;
        String systemLogin = rabbitUser;
        String systemPasscode = rabbitPassword;
        String topicPrefix = "/topic";
        String queuePrefix = "/queue";

        registry.enableStompBrokerRelay(topicPrefix, queuePrefix)
                .setRelayHost(host)
                .setRelayPort(rabbitStompPort)
                .setClientLogin(clientLogin)
                .setClientPasscode(clientPasscode)
                .setSystemLogin(systemLogin)
                .setSystemPasscode(systemPasscode)
                .setSystemHeartbeatSendInterval(60000)
                .setSystemHeartbeatReceiveInterval(60000);
    }

    /**
     * Configure client inbound channel (messages FROM client).
     * Add interceptors for authentication and rate limiting.
     */
    @Override
    public void configureClientInboundChannel(@NonNull ChannelRegistration registration) {
        registration.interceptors(webSocketAuthInterceptor, rateLimitingInterceptor);
    }
}
