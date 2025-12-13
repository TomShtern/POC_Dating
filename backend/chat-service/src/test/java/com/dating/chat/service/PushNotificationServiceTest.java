package com.dating.chat.service;

import com.dating.chat.dto.websocket.ChatMessageEvent;
import com.dating.chat.dto.websocket.MessageType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class PushNotificationServiceTest {

    private static final String USER_ID = "user1";
    private static final String TOKEN = "token123";
    private static final String PLATFORM_FCM = "fcm";
    private static final String PLATFORM_WEB = "web";
    private static final String KEY_PREFIX_TOKEN = "push:token:";
    private static final String KEY_PREFIX_SUBSCRIPTIONS = "push:subscriptions:";

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private PresenceService presenceService;

    @Mock
    private SetOperations<String, String> setOperations;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private PushNotificationService pushNotificationService;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        pushNotificationService = new PushNotificationService(redisTemplate, presenceService);
        ReflectionTestUtils.setField(pushNotificationService, "pushEnabled", true);

        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void registerPushTokenShouldSucceed() {
        pushNotificationService.registerPushToken(USER_ID, TOKEN, PLATFORM_FCM);

        verify(valueOperations).set(eq(KEY_PREFIX_TOKEN + USER_ID + ":" + PLATFORM_FCM), eq(TOKEN),
                any(Duration.class));
        verify(setOperations).add(KEY_PREFIX_SUBSCRIPTIONS + USER_ID, PLATFORM_FCM);
    }

    @Test
    void registerPushTokenShouldDoNothingWhenDisabled() {
        ReflectionTestUtils.setField(pushNotificationService, "pushEnabled", false);

        pushNotificationService.registerPushToken(USER_ID, TOKEN, PLATFORM_FCM);

        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void unregisterPushTokenShouldDeleteToken() {
        pushNotificationService.unregisterPushToken(USER_ID, PLATFORM_FCM);

        verify(redisTemplate).delete(KEY_PREFIX_TOKEN + USER_ID + ":" + PLATFORM_FCM);
        verify(setOperations).remove(KEY_PREFIX_SUBSCRIPTIONS + USER_ID, PLATFORM_FCM);
    }

    @Test
    void sendMessageNotificationShouldSkipWhenUserOnline() {
        UUID recipientId = UUID.randomUUID();
        ChatMessageEvent message = createTestMessage();

        when(presenceService.isOnline(recipientId.toString())).thenReturn(true);

        pushNotificationService.sendMessageNotification(recipientId, message);

        verify(setOperations, never()).members(anyString());
    }

    @Test
    void sendMessageNotificationShouldSendWhenUserOffline() {
        UUID recipientId = UUID.randomUUID();
        ChatMessageEvent message = createTestMessage();

        when(presenceService.isOnline(recipientId.toString())).thenReturn(false);
        when(setOperations.members(KEY_PREFIX_SUBSCRIPTIONS + recipientId)).thenReturn(Set.of(PLATFORM_FCM));
        when(valueOperations.get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_FCM)).thenReturn(TOKEN);

        pushNotificationService.sendMessageNotification(recipientId, message);

        verify(setOperations).members(KEY_PREFIX_SUBSCRIPTIONS + recipientId);
        verify(valueOperations).get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_FCM);
    }

    @Test
    void sendMessageNotificationShouldDoNothingWhenDisabled() {
        ReflectionTestUtils.setField(pushNotificationService, "pushEnabled", false);

        pushNotificationService.sendMessageNotification(UUID.randomUUID(), createTestMessage());

        verify(presenceService, never()).isOnline(anyString());
    }

    @Test
    void sendMessageNotificationShouldDoNothingWhenNoSubscriptions() {
        UUID recipientId = UUID.randomUUID();

        when(presenceService.isOnline(recipientId.toString())).thenReturn(false);
        when(setOperations.members(KEY_PREFIX_SUBSCRIPTIONS + recipientId)).thenReturn(null);

        pushNotificationService.sendMessageNotification(recipientId, createTestMessage());

        verify(valueOperations, never()).get(anyString());
    }

    @Test
    void sendMessageNotificationShouldSendToAllSubscriptions() {
        UUID recipientId = UUID.randomUUID();
        ChatMessageEvent message = createTestMessage();

        when(presenceService.isOnline(recipientId.toString())).thenReturn(false);
        when(setOperations.members(KEY_PREFIX_SUBSCRIPTIONS + recipientId))
                .thenReturn(Set.of(PLATFORM_FCM, PLATFORM_WEB));
        when(valueOperations.get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_FCM)).thenReturn("fcm-token");
        when(valueOperations.get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_WEB)).thenReturn("web-endpoint");

        pushNotificationService.sendMessageNotification(recipientId, message);

        verify(valueOperations).get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_FCM);
        verify(valueOperations).get(KEY_PREFIX_TOKEN + recipientId + ":" + PLATFORM_WEB);
    }

    @Test
    void isEnabledShouldReturnCorrectValue() {
        assertTrue(pushNotificationService.isEnabled());

        ReflectionTestUtils.setField(pushNotificationService, "pushEnabled", false);
        assertFalse(pushNotificationService.isEnabled());
    }

    @Test
    void registerPushTokenShouldNotThrowOnRedisError() {
        doThrow(new RuntimeException("Redis error"))
                .when(valueOperations).set(anyString(), anyString(), any(Duration.class));

        assertDoesNotThrow(() -> pushNotificationService.registerPushToken(USER_ID, "token", PLATFORM_FCM));
    }

    private ChatMessageEvent createTestMessage() {
        return new ChatMessageEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "John",
                "Hello, this is a test message",
                MessageType.TEXT,
                Instant.now());
    }
}
