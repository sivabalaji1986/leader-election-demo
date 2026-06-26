package com.example.appa.config;

import com.example.appa.AppProperties;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    /**
     * Defining our own RedissonClient makes the starter back off, and lets us
     * use a JSON codec so pub/sub envelopes are human-readable in Redis.
     */
    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient(AppProperties props) {
        Config config = new Config();
        config.setCodec(new JsonJacksonCodec());
        // Watchdog renews the leader lock while the JVM is alive. If the leader
        // crashes, the lock expires after this window and a follower takes over.
        config.setLockWatchdogTimeout(props.getLeaderLeaseMs());
        config.useSingleServer().setAddress(props.getRedisAddress());
        return Redisson.create(config);
    }
}
