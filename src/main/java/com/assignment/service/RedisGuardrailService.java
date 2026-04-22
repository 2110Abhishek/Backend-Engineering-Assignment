package com.assignment.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class RedisGuardrailService {

    private final StringRedisTemplate redisTemplate;

    public RedisGuardrailService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void updateViralityScore(Long postId, int points) {
        String key = "post:" + postId + ":virality_score";
        redisTemplate.opsForValue().increment(key, points);
    }

    public boolean allowBotReplyOnPost(Long postId) {
        String key = "post:" + postId + ":bot_count";
        Long currentCount = redisTemplate.opsForValue().increment(key);
        if (currentCount != null && currentCount > 100) {
            redisTemplate.opsForValue().decrement(key); // Revert the increment
            return false;
        }
        return true;
    }

    public boolean allowBotToHumanInteraction(Long botId, Long humanId) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;
        Boolean allowed = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofMinutes(10));
        return Boolean.TRUE.equals(allowed);
    }
}
