package com.connect.myapp.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());

        // Create ObjectMapper with Date/Time support
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, ObjectMapper.DefaultTyping.NON_FINAL);
        
        GenericJackson2JsonRedisSerializer jacksonSerializer = new GenericJackson2JsonRedisSerializer(mapper);
        GzipRedisSerializer gzipSerializer = new GzipRedisSerializer(jacksonSerializer);
        
        template.setValueSerializer(gzipSerializer);
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(gzipSerializer);
        return template;
    }

    @Bean
    public org.springframework.cache.CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Test Redis connectivity first — if Redis is down, fall back to in-memory cache
        // so the app can still start in local dev environments without Redis running.
        try {
            connectionFactory.getConnection().ping();
        } catch (Exception e) {
            System.err.println("[CacheConfig] Redis unavailable (" + e.getMessage() + "). Falling back to in-memory cache.");
            return new org.springframework.cache.concurrent.ConcurrentMapCacheManager();
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, ObjectMapper.DefaultTyping.NON_FINAL);
        
        GenericJackson2JsonRedisSerializer jacksonSerializer = new GenericJackson2JsonRedisSerializer(mapper);
        GzipRedisSerializer gzipSerializer = new GzipRedisSerializer(jacksonSerializer);
        
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(gzipSerializer));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
    }

    /**
     * Custom Serializer that compresses data using GZIP to stay within 30MB Redis Free Tier limits.
     */
    public static class GzipRedisSerializer implements org.springframework.data.redis.serializer.RedisSerializer<Object> {
        private final org.springframework.data.redis.serializer.RedisSerializer<Object> innerSerializer;

        public GzipRedisSerializer(org.springframework.data.redis.serializer.RedisSerializer<Object> innerSerializer) {
            this.innerSerializer = innerSerializer;
        }

        @Override
        public byte[] serialize(Object value) throws org.springframework.data.redis.serializer.SerializationException {
            byte[] serialized = innerSerializer.serialize(value);
            if (serialized == null) return null;

            try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                 java.util.zip.GZIPOutputStream gzos = new java.util.zip.GZIPOutputStream(baos)) {
                gzos.write(serialized);
                gzos.finish();
                return baos.toByteArray();
            } catch (java.io.IOException e) {
                throw new org.springframework.data.redis.serializer.SerializationException("GZIP compression failed", e);
            }
        }

        @Override
        public Object deserialize(byte[] bytes) throws org.springframework.data.redis.serializer.SerializationException {
            if (bytes == null || bytes.length == 0) return null;

            try (java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(bytes);
                 java.util.zip.GZIPInputStream gzis = new java.util.zip.GZIPInputStream(bais)) {
                byte[] decompressed = gzis.readAllBytes();
                return innerSerializer.deserialize(decompressed);
            } catch (java.io.IOException e) {
                // If it's not GZIP, try falling back to raw deserialization (handles migration)
                try {
                    return innerSerializer.deserialize(bytes);
                } catch (Exception ex) {
                    throw new org.springframework.data.redis.serializer.SerializationException("GZIP decompression failed", e);
                }
            }
        }
    }
}
