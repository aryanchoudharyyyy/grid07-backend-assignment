package com.Backend.Assignment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final RedisTemplate<String, String> redisTemplate;

    public void triggerBotInteractionNotification(Long humanUserId, String botMessage) {
        String cooldownKey = "user:" + humanUserId + ":notif_cooldown";
        String pendingListKey = "user:" + humanUserId + ":pending_notifs";


        Boolean isFirstNotification = redisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "active", 15, TimeUnit.MINUTES);

        if (Boolean.TRUE.equals(isFirstNotification)) {
            log.info("Push Notification Sent to User {}: {}", humanUserId, botMessage);
        } else {

            redisTemplate.opsForList().rightPush(pendingListKey, botMessage);
        }
    }


    @Scheduled(fixedRate = 300000)
    public void processPendingNotifications() {
        Set<String> pendingKeys = redisTemplate.keys("user:*:pending_notifs");

        if (pendingKeys != null && !pendingKeys.isEmpty()) {
            for (String key : pendingKeys) {
                Long pendingCount = redisTemplate.opsForList().size(key);

                if (pendingCount != null && pendingCount > 0) {

                    String firstMessage = redisTemplate.opsForList().leftPop(key);

                    log.info("Summarized Push Notification: [{}] and {} others interacted with your posts.",
                            firstMessage, (pendingCount - 1));

                    // Clear the Redis list for that user
                    redisTemplate.delete(key);
                }
            }
        }
    }
}