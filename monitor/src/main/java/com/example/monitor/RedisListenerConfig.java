package com.example.monitor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Subscribes to the Redis channels App-A uses and forwards every message to
 * connected browsers. Nothing here is App-A specific beyond the channel names.
 */
@Configuration
public class RedisListenerConfig {

    @Bean
    public RedisMessageListenerContainer redisContainer(RedisConnectionFactory connectionFactory,
                                                        MonitorStream stream) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        MessageListener listener = (Message message, byte[] pattern) -> {
            String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
            String body = new String(message.getBody(), StandardCharsets.UTF_8);

            String kind;
            if (channel.equals("app-b:requests")) {
                kind = "request";          // follower -> leader -> App-B
            } else if (channel.startsWith("app-a:reply:")) {
                kind = "reply";            // leader -> origin instance
            } else {
                kind = "lock-event";       // Redisson lock notifications
            }

            Map<String, Object> event = new HashMap<>();
            event.put("channel", channel);
            event.put("kind", kind);
            event.put("body", body);
            event.put("ts", System.currentTimeMillis());
            stream.broadcast("pubsub", event);
        };

        container.addMessageListener(listener, List.of(
                new ChannelTopic("app-b:requests"),
                new PatternTopic("app-a:reply:*"),
                new PatternTopic("redisson_lock__channel:*")
        ));
        return container;
    }
}
