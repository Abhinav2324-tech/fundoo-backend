package com.bridgelabz.fundoonotes.service;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RevokedSessionCache {
    private static final Logger LOG = LoggerFactory.getLogger(RevokedSessionCache.class);
    private static final String PREFIX = "fundoo:revoked-session:";
    private final StringRedisTemplate redis;
    private final boolean enabled;

    public RevokedSessionCache(StringRedisTemplate redis, @Value("${fundoo.redis.enabled:false}") boolean enabled) {
        this.redis = redis;
        this.enabled = enabled;
    }

    public boolean isRevoked(String digest) {
        if (!enabled) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redis.hasKey(PREFIX + digest));
        } catch (DataAccessException unavailable) {
            LOG.debug("Session revocation cache unavailable", unavailable);
            return false;
        }
    }

    public void remember(String digest, Duration lifetime) {
        if (enabled) {
            try {
                redis.opsForValue().set(PREFIX + digest, "1", lifetime);
            } catch (DataAccessException unavailable) {
                LOG.debug("Could not update the session revocation cache", unavailable);
            }
        }
    }
}
