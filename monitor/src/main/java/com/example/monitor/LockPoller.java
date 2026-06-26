package com.example.monitor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Polls the leader lock once a second and pushes its state to browsers:
 *  - the current leader instance-id (from the app-b:leader:current key)
 *  - the lock's remaining TTL (so you can watch the watchdog renew it)
 *  - the raw lock owner token (Redisson clientUUID:threadId)
 */
@Component
public class LockPoller {

    private static final String LOCK_KEY = "app-b-leader-lock";
    private static final String LEADER_KEY = "app-b:leader:current";

    private final StringRedisTemplate redis;
    private final MonitorStream stream;

    public LockPoller(StringRedisTemplate redis, MonitorStream stream) {
        this.redis = redis;
        this.stream = stream;
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        Map<String, Object> state = new HashMap<>();
        try {
            String leader = redis.opsForValue().get(LEADER_KEY);
            Long ttlMs = redis.getExpire(LOCK_KEY, TimeUnit.MILLISECONDS); // -2 no key, -1 no ttl

            String ownerToken = null;
            Map<Object, Object> lockHash = redis.opsForHash().entries(LOCK_KEY);
            if (!lockHash.isEmpty()) {
                ownerToken = lockHash.keySet().iterator().next().toString();
            }

            state.put("leaderInstance", leader);             // may be null between leaders
            state.put("lockHeld", ttlMs != null && ttlMs > -2);
            state.put("lockTtlMs", ttlMs);
            state.put("ownerToken", ownerToken);
            state.put("ts", System.currentTimeMillis());
        } catch (Exception e) {
            state.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        stream.broadcast("lock", state);
    }
}
