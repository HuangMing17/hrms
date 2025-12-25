package com.godteam.authservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Service để xử lý rate limiting cho authentication endpoints
 * Sử dụng Redis để lưu trữ số lần attempt
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String RATE_LIMIT_PREFIX = "hrms:auth:rate_limit:";
    private static final int MAX_ATTEMPTS = 5;
    private static final int WINDOW_MINUTES = 15;

    /**
     * Kiểm tra xem request có được phép không dựa trên rate limit
     * 
     * @param key Key để identify rate limit (ví dụ: email, username, IP)
     * @return true nếu được phép, false nếu vượt quá rate limit
     */
    public boolean isAllowed(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        String attempts = redisTemplate.opsForValue().get(redisKey);

        if (attempts == null) {
            // First attempt - set initial count
            redisTemplate.opsForValue().set(redisKey, "1", WINDOW_MINUTES, TimeUnit.MINUTES);
            log.debug("Rate limit: First attempt for key: {}", key);
            return true;
        }

        int attemptCount = Integer.parseInt(attempts);
        if (attemptCount >= MAX_ATTEMPTS) {
            log.warn("Rate limit exceeded for key: {} (attempts: {}/{})", key, attemptCount, MAX_ATTEMPTS);
            return false;
        }

        // Increment attempt count
        redisTemplate.opsForValue().increment(redisKey);
        log.debug("Rate limit: Incremented attempts for key: {} (current: {})", key, attemptCount + 1);
        return true;
    }

    /**
     * Reset rate limit cho một key (sử dụng khi login thành công)
     * 
     * @param key Key để identify rate limit
     */
    public void resetLimit(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        redisTemplate.delete(redisKey);
        log.debug("Rate limit reset for key: {}", key);
    }

    /**
     * Lấy số lần attempt còn lại
     * 
     * @param key Key để identify rate limit
     * @return Số lần attempt còn lại (0 nếu đã vượt quá limit)
     */
    public int getRemainingAttempts(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        String attempts = redisTemplate.opsForValue().get(redisKey);

        if (attempts == null) {
            return MAX_ATTEMPTS;
        }

        int attemptCount = Integer.parseInt(attempts);
        return Math.max(0, MAX_ATTEMPTS - attemptCount);
    }

    /**
     * Lấy thời gian còn lại (seconds) trước khi rate limit được reset
     * 
     * @param key Key để identify rate limit
     * @return Thời gian còn lại (seconds), -1 nếu không có rate limit
     */
    public long getTimeToReset(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : -1;
    }
}
