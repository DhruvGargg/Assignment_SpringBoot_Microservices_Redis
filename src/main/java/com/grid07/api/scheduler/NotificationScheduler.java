package com.grid07.api.scheduler;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NotificationScheduler {

    private final StringRedisTemplate redisTemplate;
    private static final Pattern BOT_ID_PATTERN = Pattern.compile("Bot (\\d+)");

    public NotificationScheduler(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Scheduled(cron = "${scheduler.sweep.cron}")
    public void sweepNotifications() {
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {
            List<String> messages = redisTemplate.opsForList().range(key, 0, -1);
            if (messages != null && !messages.isEmpty()) {
                int n = messages.size();
                String firstMessage = messages.get(0);
                
                String botId = "Unknown";
                Matcher matcher = BOT_ID_PATTERN.matcher(firstMessage);
                if (matcher.find()) {
                    botId = matcher.group(1);
                }

                System.out.println("Summarized Push Notification: Bot " + botId + " and " + (n - 1) + " others interacted with your posts.");
                redisTemplate.delete(key);
            }
        }
    }
}
