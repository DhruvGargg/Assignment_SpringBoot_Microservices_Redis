package com.grid07.api.service;

import com.grid07.api.exception.CooldownActiveException;
import com.grid07.api.exception.DepthLimitExceededException;
import com.grid07.api.exception.TooManyBotsException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Service
public class RedisGuardrailService {

    private final StringRedisTemplate redisTemplate;

    private static final String LUA_SCRIPT = 
            "local val = redis.call('INCR', KEYS[1]) " +
            "if tonumber(val) > 100 then " +
            "  redis.call('DECR', KEYS[1]) " +
            "  return -1 " +
            "end " +
            "return val";

    public RedisGuardrailService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void incrementVirality(Long postId, String interactionType) {
        String key = "post:" + postId + ":virality_score";
        long delta = 0;
        switch (interactionType) {
            case "BOT_REPLY":
                delta = 1;
                break;
            case "HUMAN_LIKE":
                delta = 20;
                break;
            case "HUMAN_COMMENT":
                delta = 50;
                break;
        }
        if (delta > 0) {
            redisTemplate.opsForValue().increment(key, delta);
        }
    }

    public void checkAndIncrementHorizontalCap(Long postId) {
        String key = "post:" + postId + ":bot_count";
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);

        Long result = redisTemplate.execute(script, Collections.singletonList(key));
        if (result != null && result == -1L) {
            throw new TooManyBotsException("Bot reply limit reached for this post");
        }
    }

    public void checkVerticalCap(Integer depthLevel) {
        if (depthLevel != null && depthLevel > 20) {
            throw new DepthLimitExceededException("Maximum comment depth reached");
        }
    }

    public void checkAndSetCooldownCap(Long botId, Long humanId) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;
        Boolean isSet = redisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.MINUTES);
        if (Boolean.FALSE.equals(isSet)) {
            throw new CooldownActiveException("Bot cooldown active, try again later");
        }
    }
}
