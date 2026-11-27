package com.eldercare.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettucePoolingClientConfiguration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.util.StringUtils;

import java.time.Duration;

/**
 * Redis 连接与序列化配置。
 * <p>按开发文档 3.7 节分库使用：
 * <ul>
 *   <li>cache（db0）：政策/画像等可淘汰的缓存，读写走 cacheStringRedisTemplate（@Primary）与 cacheRedisTemplate；</li>
 *   <li>state（db1）：登录 token、排队队列、客服在线状态、限流计数等不可丢状态，读写走 stateStringRedisTemplate。</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(RedisProperties.class)
public class RedisConfig {

    /**
     * 缓存实例连接工厂（db0），业务缓存默认使用。
     */
    @Bean(name = "cacheConnectionFactory")
    @Primary
    @ConditionalOnProperty(prefix = "ec.redis.cache", name = "enabled", havingValue = "true", matchIfMissing = true)
    public LettuceConnectionFactory cacheConnectionFactory(RedisProperties properties) {
        return createConnectionFactory(properties.getCache());
    }

    /**
     * 状态实例连接工厂（db1），存放登录态、排队、限流等状态数据。
     */
    @Bean(name = "stateConnectionFactory")
    @ConditionalOnProperty(prefix = "ec.redis.state", name = "enabled", havingValue = "true", matchIfMissing = true)
    public LettuceConnectionFactory stateConnectionFactory(RedisProperties properties) {
        return createConnectionFactory(properties.getState());
    }

    /**
     * 缓存实例的字符串模板（db0），存入 JSON 字符串，默认注入。
     */
    @Bean(name = "cacheStringRedisTemplate")
    @Primary
    @ConditionalOnProperty(prefix = "ec.redis.cache", name = "enabled", havingValue = "true", matchIfMissing = true)
    public StringRedisTemplate cacheStringRedisTemplate(
            @Qualifier("cacheConnectionFactory") LettuceConnectionFactory cacheConnectionFactory) {
        return buildStringRedisTemplate(cacheConnectionFactory);
    }

    /**
     * 状态实例的字符串模板（db1），用于登录 token、排队队列、限流计数等。
     */
    @Bean(name = "stateStringRedisTemplate")
    @ConditionalOnProperty(prefix = "ec.redis.state", name = "enabled", havingValue = "true", matchIfMissing = true)
    public StringRedisTemplate stateStringRedisTemplate(
            @Qualifier("stateConnectionFactory") LettuceConnectionFactory stateConnectionFactory) {
        return buildStringRedisTemplate(stateConnectionFactory);
    }

    /**
     * 缓存实例的对象模板（db0），key 为字符串，value 为 JSON（支持 LocalDateTime）。
     */
    @Bean(name = "cacheRedisTemplate")
    @Primary
    @ConditionalOnProperty(prefix = "ec.redis.cache", name = "enabled", havingValue = "true", matchIfMissing = true)
    public RedisTemplate<String, Object> cacheRedisTemplate(
            @Qualifier("cacheConnectionFactory") LettuceConnectionFactory cacheConnectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(cacheConnectionFactory);

        StringRedisSerializer keySerializer = new StringRedisSerializer();
        GenericJackson2JsonRedisSerializer valueSerializer =
                new GenericJackson2JsonRedisSerializer(buildObjectMapper());

        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 按实例配置构建 Lettuce 连接工厂，数据库号、超时、连接池参数均取自配置。
     */
    private LettuceConnectionFactory createConnectionFactory(RedisProperties.Instance instance) {
        RedisStandaloneConfiguration standalone = new RedisStandaloneConfiguration();
        standalone.setHostName(instance.getHost());
        standalone.setPort(instance.getPort());
        standalone.setDatabase(instance.getDatabase());
        if (StringUtils.hasText(instance.getPassword())) {
            standalone.setPassword(RedisPassword.of(instance.getPassword()));
        }

        LettuceClientConfiguration clientConfiguration = buildClientConfiguration(instance);

        return new LettuceConnectionFactory(standalone, clientConfiguration);
    }

    /**
     * 构建 Lettuce 客户端配置（连接池 + 命令超时）。
     */
    private LettuceClientConfiguration buildClientConfiguration(RedisProperties.Instance instance) {
        RedisProperties.Pool pool = instance.getLettuce().getPool();

        GenericObjectPoolConfig<Object> poolConfig = new GenericObjectPoolConfig<>();
        poolConfig.setMaxTotal(pool.getMaxActive());
        poolConfig.setMaxIdle(pool.getMaxIdle());
        poolConfig.setMinIdle(pool.getMinIdle());
        poolConfig.setMaxWait(pool.getMaxWait());

        Duration timeout = instance.getTimeout() == null ? Duration.ofSeconds(3) : instance.getTimeout();

        return LettucePoolingClientConfiguration.builder()
                .poolConfig(poolConfig)
                .commandTimeout(timeout)
                .build();
    }

    /**
     * 构建纯字符串序列化的 StringRedisTemplate。
     */
    private StringRedisTemplate buildStringRedisTemplate(LettuceConnectionFactory connectionFactory) {
        StringRedisTemplate template = new StringRedisTemplate();
        template.setConnectionFactory(connectionFactory);
        StringRedisSerializer serializer = new StringRedisSerializer();
        template.setKeySerializer(serializer);
        template.setHashKeySerializer(serializer);
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 构建带 JavaTimeModule 的 ObjectMapper，保证 LocalDateTime 等 Java 8 时间类型可正常序列化/反序列化。
     */
    private ObjectMapper buildObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY);
        return objectMapper;
    }
}
