package com.assignment.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class NotificationSweeper {

    private static final Logger logger = LoggerFactory.getLogger(NotificationSweeper.class);
    private final StringRedisTemplate redisTemplate;

    public NotificationSweeper(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Scheduled(cron = "0 */5 * * * *") // Runs every 5 minutes
    public void sweepNotifications() {
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {
            String userIdStr = key.split(":")[1];
            
            // Pop/Read all pending messages
            List<String> messages = redisTemplate.opsForList().range(key, 0, -1);
            if (messages != null && !messages.isEmpty()) {
                int count = messages.size();
                String firstMessage = messages.get(0);
                
                // For simplicity in message summary:
                // Expected first message format: "Bot X replied to your post"
                // The exact grammar requirement: "Summarized Push Notification: Bot X and [N] others interacted with your posts."
                // I will extract "Bot X" if possible or just use a generic representation.
                String botName = extractBotName(firstMessage);
                
                int others = count - 1;
                if (others > 0) {
                    logger.info("Summarized Push Notification for User {}: {} and {} others interacted with your posts.", userIdStr, botName, others);
                } else {
                    logger.info("Summarized Push Notification for User {}: {} interacted with your posts.", userIdStr, botName);
                }
                
                // Clear the list
                redisTemplate.delete(key);
            }
        }
    }

    private String extractBotName(String message) {
        if (message.startsWith("Bot ")) {
            int spaceIndex = message.indexOf(" ", 4);
            if (spaceIndex != -1) {
                return message.substring(0, spaceIndex);
            }
        }
        // Fallback
        return "A Bot";
    }
}
