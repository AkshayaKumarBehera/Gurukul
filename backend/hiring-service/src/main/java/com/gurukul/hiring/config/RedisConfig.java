package com.gurukul.hiring.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

    /**
     * Backs {@code @Cacheable("jobSearch")} on the requisition list/search
     * queries — short TTL since a newly published requisition should show up
     * for candidates quickly, per NFR-01's latency budget rather than
     * NFR-03's availability budget.
     *
     * <p>Uses its own {@link ObjectMapper} rather than the app's shared REST
     * one: cached values are generic types like {@code PageResponse<RequisitionResponse>},
     * and generics are erased at runtime — without embedded type info,
     * Jackson has no way to know the {@code items} list holds
     * {@code RequisitionResponse} rather than a generic map, so a cache-hit
     * read comes back as {@code LinkedHashMap}s instead of the real DTOs.
     * Default typing fixes that, but it isn't safe to turn on for the shared
     * REST mapper (that one decides how to deserialize untrusted
     * client-submitted JSON); scoped to a cache-only mapper — Redis only
     * ever holds values this app wrote itself — the usual
     * deserialization-gadget risk doesn't apply.
     *
     * <p>{@code DefaultTyping.EVERYTHING}, not {@code NON_FINAL}: our DTOs
     * are records, which are implicitly final, and {@code NON_FINAL}
     * specifically skips adding a type id for final classes — fine when a
     * field's declared type gives Jackson enough context, but there's no
     * such context for a cache entry serialized/deserialized as a bare
     * {@code Object}. Without a type id every cache read (not just the
     * generic content, the root value itself) fails the same way.
     *
     * <p>{@link LaissezFaireSubTypeValidator} rather than an explicit
     * allowlist: cached values can nest arbitrary JDK types (this DTO graph
     * alone needs {@code java.time.Instant}, {@code java.math.BigDecimal},
     * {@code java.util.*}), and allowlisting them one exception at a time
     * is the same trap {@code NON_FINAL} was. This is exactly what Spring
     * Data Redis's own {@code GenericJackson2JsonRedisSerializer()} no-arg
     * constructor uses by default — safe here for the same reason default
     * typing is: this cache only ever deserializes values the app wrote.
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory, ObjectMapper objectMapper) {
        ObjectMapper cacheObjectMapper = objectMapper.copy();
        cacheObjectMapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.EVERYTHING,
                com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY);

        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(2))
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new GenericJackson2JsonRedisSerializer(cacheObjectMapper)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
    }
}
