package com.dating.chat.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class RateLimitServiceTest {

    private static final String USER_ID = "user1";
    private static final String DESTINATION_SEND = "chat.send";
    private static final String DESTINATION_TYPING = "chat.typing";

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    private RateLimitService rateLimitService;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        rateLimitService = new RateLimitService(redisTemplate);
        ReflectionTestUtils.setField(rateLimitService, "rateLimitEnabled", true);
        ReflectionTestUtils.setField(rateLimitService, "messagesPerSecond", 10);
        ReflectionTestUtils.setField(rateLimitService, "windowSeconds", 1);
        ReflectionTestUtils.setField(rateLimitService, "burstMultiplier", 1.5);

        lenient().when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
    }

    @Test
    void isAllowedShouldReturnTrueWhenDisabled() {
        ReflectionTestUtils.setField(rateLimitService, "rateLimitEnabled", false);

        boolean result = rateLimitService.isAllowed(USER_ID, DESTINATION_SEND);

        assertTrue(result);
        verify(redisTemplate, never()).opsForZSet();
    }

    @Test
    void isAllowedShouldReturnTrueWhenUnderLimit() {
        when(zSetOperations.zCard(anyString())).thenReturn(5L);
        when(zSetOperations.add(anyString(), anyString(), anyDouble())).thenReturn(true);

        boolean result = rateLimitService.isAllowed(USER_ID, DESTINATION_SEND);

        assertTrue(result);
        verify(zSetOperations).removeRangeByScore(anyString(), anyDouble(), anyDouble());
        verify(zSetOperations).add(anyString(), anyString(), anyDouble());
    }

    @Test
    void isAllowedShouldReturnFalseWhenAtLimit() {
        // 10 * 1.5 = 15 for chat.send
        when(zSetOperations.zCard(anyString())).thenReturn(15L);

        boolean result = rateLimitService.isAllowed(USER_ID, DESTINATION_SEND);

        assertFalse(result);
        verify(zSetOperations, never()).add(anyString(), anyString(), anyDouble());
    }

    @Test
    void isAllowedShouldFailClosedOnRedisError() {
        when(zSetOperations.removeRangeByScore(anyString(), anyDouble(), anyDouble()))
                .thenThrow(new RuntimeException("Redis error"));

        boolean result = rateLimitService.isAllowed(USER_ID, DESTINATION_SEND);

        assertFalse(result); // Fails closed for security
    }

    @Test
    void getRemainingQuotaShouldReturnCorrectValue() {
        when(zSetOperations.zCard(anyString())).thenReturn(5L);

        int remaining = rateLimitService.getRemainingQuota(USER_ID, DESTINATION_SEND);

        assertEquals(10, remaining); // 15 - 5
    }

    @Test
    void getRemainingQuotaShouldReturnMaxValueWhenDisabled() {
        ReflectionTestUtils.setField(rateLimitService, "rateLimitEnabled", false);

        int remaining = rateLimitService.getRemainingQuota(USER_ID, DESTINATION_SEND);

        assertEquals(Integer.MAX_VALUE, remaining);
    }

    @Test
    void isAllowedShouldHaveDifferentLimitsForDifferentDestinations() {
        // chat.typing has 2x multiplier
        when(zSetOperations.zCard(anyString())).thenReturn(20L);
        when(zSetOperations.add(anyString(), anyString(), anyDouble())).thenReturn(true);

        boolean result = rateLimitService.isAllowed(USER_ID, DESTINATION_TYPING);

        assertTrue(result); // 10 * 1.5 * 2 = 30 > 20
    }
}
