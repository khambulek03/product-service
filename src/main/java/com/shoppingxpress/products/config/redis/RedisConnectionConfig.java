package com.shoppingxpress.products.config.redis;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.MaintNotificationsConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

@Slf4j
@Configuration
public class RedisConnectionConfig {

    @Bean
    public LettuceClientConfigurationBuilderCustomizer lettuceClientConfigurationBuilderCustomizer() {
        return clientConfigurationBuilder -> clientConfigurationBuilder.clientOptions(
                ClientOptions.builder()
                        .maintNotificationsConfig(MaintNotificationsConfig.disabled())
                        .build()
        );
    }

    @Bean
    public StringRedisTemplate redisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }

    @Bean
    public ApplicationRunner redisConnectionTest(RedisConnectionFactory connectionFactory) {
        return args -> {
            try (RedisConnection connection = connectionFactory.getConnection()) {
                log.info("Redis PING response: {}", connection.ping());
            }
            catch (Exception exception) {
                log.error("Redis connection test failed", exception);
            }
        };
    }

    @Bean
    public ApplicationRunner redisTemplateTest(StringRedisTemplate redisTemplate) {
        return args -> {
            try {
                redisTemplate.opsForValue().set("redis:diagnostic", "spring-boot-test");
                String result = redisTemplate.opsForValue().get("redis:diagnostic");
                log.info("Spring RedisTemplate test result: {}", result);
                redisTemplate.delete("redis:diagnostic");
            } catch (Exception exception) {
                log.error("Spring RedisTemplate test failed", exception);
            }
        };
    }
}
