package com.dating.user.config;

import com.dating.user.repository.UserRepository;
import com.dating.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Cache warming component for User Service.
 * Pre-loads frequently accessed user profiles on application startup.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class CacheWarmer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;

    private final org.springframework.beans.factory.ObjectProvider<CacheWarmer> selfProvider;

    // Maximum number of users to warm cache for
    private static final int MAX_USERS_TO_WARM = 1000;

    // Consider users active if they logged in within last 7 days
    private static final int ACTIVE_DAYS_THRESHOLD = 7;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Starting cache warming for User Service...");
        // Use self-injection to ensure @Async proxy is used
        selfProvider.getIfAvailable(() -> this).warmCaches();
    }

    @Async
    public void warmCaches() {
        try {
            Instant threshold = Instant.now().minus(ACTIVE_DAYS_THRESHOLD, ChronoUnit.DAYS);

            // Get recently active users
            var activeUsers = userRepository.findByLastLoginAtAfterOrderByLastLoginAtDesc(
                    threshold, PageRequest.of(0, MAX_USERS_TO_WARM));

            log.info("Found {} recently active users to warm cache for", activeUsers.getContent().size());

            // Warm user profile cache
            int warmedProfiles = 0;
            for (var user : activeUsers.getContent()) {
                if (warmUserProfile(user)) {
                    warmedProfiles++;
                }
            }

            log.info("Cache warming completed. Warmed profile cache for {} users", warmedProfiles);

        } catch (Exception e) {
            log.error("Cache warming failed: {}", e.getMessage(), e);
        }
    }

    private boolean warmUserProfile(com.dating.user.model.User user) {
        try {
            // This will populate the cache via @Cacheable
            if (user.getId() != null) {
                userService.getUserById(user.getId());
                return true;
            }
        } catch (Exception e) {
            log.debug("Failed to warm cache for user {}: {}", user.getId(), e.getMessage());
        }
        return false;
    }
}
