package com.aireview.config;

import com.aireview.service.ImRedisCache;
import com.aireview.service.MessageStreamService;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/** IM 实时消息：用 Redis Pub/Sub 替代进程内直接投递，使多实例部署也能收到消息。 */
@Configuration
public class RedisPubSubConfig {

    @Bean
    public RedisMessageListenerContainer imMessageListenerContainer(
        RedisConnectionFactory connectionFactory, MessageStreamService messageStreamService) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener((message, pattern) -> {
            String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
            if (!channel.startsWith(ImRedisCache.CHANNEL_PREFIX)) {
                return;
            }
            try {
                Long userId = Long.valueOf(channel.substring(ImRedisCache.CHANNEL_PREFIX.length()));
                messageStreamService.deliverFromRedis(userId,
                    new String(message.getBody(), StandardCharsets.UTF_8));
            } catch (NumberFormatException ignored) {
                // 忽略非法频道，避免影响其他订阅者
            }
        }, new PatternTopic(ImRedisCache.CHANNEL_PREFIX + "*"));
        return container;
    }
}
