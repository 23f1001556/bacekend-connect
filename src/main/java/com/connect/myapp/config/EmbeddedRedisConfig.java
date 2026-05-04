package com.connect.myapp.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Configuration;
import redis.embedded.RedisServer;

@Configuration
public class EmbeddedRedisConfig {

    private RedisServer redisServer;

    @PostConstruct
    public void startRedis() {
        try {
            redisServer = RedisServer.builder()
                .port(6379)
                .setting("maxheap 128mb")
                .setting("bind 127.0.0.1")
                .build();
            redisServer.start();
            System.out.println(">>> Local Embedded Redis started on port 6379");
        } catch (Exception e) {
            System.err.println(">>> Failed to start Embedded Redis: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @PreDestroy
    public void stopRedis() {
        if (redisServer != null) {
            redisServer.stop();
            System.out.println(">>> Local Embedded Redis stopped");
        }
    }
}
