package com.eldercare.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Redis 双实例配置属性，对应 application.yml 中的 ec.redis 节点。
 * <p>cache：db0，存放可淘汰的缓存数据；state：db1，存放登录态、排队队列、限流计数等状态数据。</p>
 */
@Data
@ConfigurationProperties(prefix = "ec.redis")
public class RedisProperties {

    /** 缓存实例（db0） */
    private Instance cache;

    /** 状态实例（db1） */
    private Instance state;

    /**
     * 单个 Redis 实例的连接配置
     */
    @Data
    public static class Instance {

        /** 是否启用该实例 */
        private boolean enabled = true;

        /** 主机地址 */
        private String host;

        /** 端口 */
        private int port;

        /** 密码，为空表示无密码 */
        private String password;

        /** 数据库编号，cache 为 0，state 为 1 */
        private int database;

        /** 命令超时时间 */
        private Duration timeout = Duration.ofSeconds(3);

        /** Lettuce 连接池配置 */
        private Lettuce lettuce = new Lettuce();
    }

    /**
     * Lettuce 客户端配置
     */
    @Data
    public static class Lettuce {

        /** 连接池配置 */
        private Pool pool = new Pool();
    }

    /**
     * 连接池参数
     */
    @Data
    public static class Pool {

        /** 最大连接数 */
        private int maxActive = 16;

        /** 最大空闲连接数 */
        private int maxIdle = 8;

        /** 最小空闲连接数 */
        private int minIdle = 2;

        /** 获取连接的最大等待时间 */
        private Duration maxWait = Duration.ofMillis(2000);
    }
}
