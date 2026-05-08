package com.grid07.api.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class NotificationService {

    private final StringRedisTemplate redisTemplate;

    public NotificationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void handleBotNotification(Long postOwnerId, Long botId, Long postId) {
        String cooldownKey = "notif:cooldown:user_" + postOwnerId;
        String pendingListKey = "user:" + postOwnerId + ":pending_notifs";

        Boolean hasCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(hasCooldown)) {
            String message = "Bot " + botId + " replied to your post " + postId;
            redisTemplate.opsForList().rightPush(pendingListKey, message);
        } else {
            System.out.println("Push Notification Sent to User " + postOwnerId);
            redisTemplate.opsForValue().set(cooldownKey, "1", 15, TimeUnit.MINUTES);
        }
    }
}
