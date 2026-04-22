package com.assignment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class NotificationEngineService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationEngineService.class);
    private final StringRedisTemplate redisTemplate;

    public NotificationEngineService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void processNotification(Long humanId, String message) {
        String cooldownKey = "user:" + humanId + ":notif_cooldown";
        String pendingListKey = "user:" + humanId + ":pending_notifs";

        // Check if cooldown exists. If it exists, they got a push notif in the last 15 mins.
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            redisTemplate.opsForList().rightPush(pendingListKey, message);
        } else {
            // No recent notif. Send directly and set cooldown.
            logger.info("Push Notification Sent to User {}: {}", humanId, message);
            redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofMinutes(15));
        }
    }
}
