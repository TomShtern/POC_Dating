package com.dating.chat.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class IdempotencyServiceTest {

    private static final String USER_ID = "user1";
    private static final String KEY = "key1";
    private static final String REDIS_KEY = "idempotency:user1:key1";
    private static final String VALUE_1 = "1";

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private IdempotencyService idempotencyService;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        idempotencyService = new IdempotencyService(redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void checkAndSetShouldReturnTrueForNewKey() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);

        boolean result = idempotencyService.checkAndSet(USER_ID, KEY);

        assertTrue(result);
        verify(valueOperations).setIfAbsent(eq(REDIS_KEY), eq(VALUE_1), any(Duration.class));
    }

    @Test
    void checkAndSetShouldReturnFalseForExistingKey() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        boolean result = idempotencyService.checkAndSet(USER_ID, KEY);

        assertFalse(result);
    }

    @Test
    void checkAndSetShouldReturnTrueForNullKey() {
        boolean result = idempotencyService.checkAndSet(USER_ID, null);

        assertTrue(result);
        verify(valueOperations, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void checkAndSetShouldReturnTrueForEmptyKey() {
        boolean result = idempotencyService.checkAndSet(USER_ID, "");

        assertTrue(result);
        verify(valueOperations, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void checkAndSetShouldReturnFalseOnRedisError() {
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenThrow(new RuntimeException("Redis error"));

        boolean result = idempotencyService.checkAndSet(USER_ID, KEY);

        assertFalse(result); // Fails closed for security
    }

    @Test
    void generateKeyShouldReturnUniqueKeys() {
        String key1 = idempotencyService.generateKey();
        String key2 = idempotencyService.generateKey();

        assertNotNull(key1);
        assertNotNull(key2);
        assertNotEquals(key1, key2);
    }

    @Test
    void clearShouldDeleteKey() {
        idempotencyService.clear(USER_ID, KEY);

        verify(redisTemplate).delete(REDIS_KEY);
    }

    @Test
    void clearShouldDoNothingForNullKey() {
        idempotencyService.clear(USER_ID, null);

        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void clearShouldDoNothingForEmptyKey() {
        idempotencyService.clear(USER_ID, "");

        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void clearShouldNotThrowOnRedisError() {
        doThrow(new RuntimeException("Redis error")).when(redisTemplate).delete(anyString());

        assertDoesNotThrow(() -> idempotencyService.clear(USER_ID, KEY));
    }
}
