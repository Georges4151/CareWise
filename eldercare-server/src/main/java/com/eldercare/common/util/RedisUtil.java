package com.eldercare.common.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Redis 操作工具。
 * <p>cache 走 db0（可淘汰缓存），state 走 db1（登录态、排队、限流等）。
 * 所有方法内部容错：Redis 不可用时记录 warn 并返回安全默认值，不阻断主流程。</p>
 */
@Slf4j
@Component
public class RedisUtil {

    /** 解锁 Lua：值一致才删除，避免误删他人锁 */
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate cache;
    private final StringRedisTemplate state;

    public RedisUtil(@Qualifier("cacheStringRedisTemplate") StringRedisTemplate cache,
                     @Qualifier("stateStringRedisTemplate") StringRedisTemplate state) {
        this.cache = cache;
        this.state = state;
    }

    // ------------------------------------------------------------------
    // cache（db0）
    // ------------------------------------------------------------------

    public void set(String key, String value) {
        try {
            cache.opsForValue().set(key, value);
        } catch (Exception e) {
            warn("set", key, e);
        }
    }

    public void set(String key, String value, Duration timeout) {
        try {
            cache.opsForValue().set(key, value, timeout);
        } catch (Exception e) {
            warn("set", key, e);
        }
    }

    public String get(String key) {
        try {
            return cache.opsForValue().get(key);
        } catch (Exception e) {
            warn("get", key, e);
            return null;
        }
    }

    public void delete(String key) {
        try {
            cache.delete(key);
        } catch (Exception e) {
            warn("delete", key, e);
        }
    }

    public boolean hasKey(String key) {
        try {
            return Boolean.TRUE.equals(cache.hasKey(key));
        } catch (Exception e) {
            warn("hasKey", key, e);
            return false;
        }
    }

    public long increment(String key, long delta) {
        try {
            Long value = cache.opsForValue().increment(key, delta);
            return value == null ? -1 : value;
        } catch (Exception e) {
            warn("increment", key, e);
            return -1;
        }
    }

    public boolean expire(String key, Duration timeout) {
        try {
            return Boolean.TRUE.equals(cache.expire(key, timeout));
        } catch (Exception e) {
            warn("expire", key, e);
            return false;
        }
    }

    /**
     * 按模式扫描 key（使用 SCAN，避免 KEYS 阻塞）。
     */
    public Set<String> keys(String pattern) {
        Set<String> result = new HashSet<>();
        try (Cursor<String> cursor = cache.scan(ScanOptions.scanOptions().match(pattern).count(1000).build())) {
            cursor.forEachRemaining(result::add);
        } catch (Exception e) {
            warn("keys", pattern, e);
            return Collections.emptySet();
        }
        return result;
    }

    public void hashSet(String key, String field, String value) {
        try {
            cache.opsForHash().put(key, field, value);
        } catch (Exception e) {
            warn("hashSet", key, e);
        }
    }

    public String hashGet(String key, String field) {
        try {
            Object value = cache.opsForHash().get(key, field);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            warn("hashGet", key, e);
            return null;
        }
    }

    public void hashDelete(String key, String field) {
        try {
            cache.opsForHash().delete(key, field);
        } catch (Exception e) {
            warn("hashDelete", key, e);
        }
    }

    public Map<String, String> hashEntries(String key) {
        Map<String, String> result = new HashMap<>();
        try {
            Map<Object, Object> entries = cache.opsForHash().entries(key);
            entries.forEach((k, v) -> result.put(String.valueOf(k), v == null ? null : String.valueOf(v)));
        } catch (Exception e) {
            warn("hashEntries", key, e);
        }
        return result;
    }

    public double zsetIncr(String key, String member, double delta) {
        try {
            Double score = cache.opsForZSet().incrementScore(key, member, delta);
            return score == null ? 0D : score;
        } catch (Exception e) {
            warn("zsetIncr", key, e);
            return 0D;
        }
    }

    /**
     * 取分数倒序前 n 名成员。
     */
    public List<String> zsetTop(String key, long n) {
        try {
            Set<String> members = cache.opsForZSet().reverseRange(key, 0, n - 1);
            return members == null ? Collections.emptyList() : new ArrayList<>(members);
        } catch (Exception e) {
            warn("zsetTop", key, e);
            return Collections.emptyList();
        }
    }

    public Double zsetScore(String key, String member) {
        try {
            return cache.opsForZSet().score(key, member);
        } catch (Exception e) {
            warn("zsetScore", key, e);
            return null;
        }
    }

    // ------------------------------------------------------------------
    // state（db1）
    // ------------------------------------------------------------------

    public void stateSet(String key, String value) {
        try {
            state.opsForValue().set(key, value);
        } catch (Exception e) {
            warn("stateSet", key, e);
        }
    }

    public void stateSet(String key, String value, Duration timeout) {
        try {
            state.opsForValue().set(key, value, timeout);
        } catch (Exception e) {
            warn("stateSet", key, e);
        }
    }

    public String stateGet(String key) {
        try {
            return state.opsForValue().get(key);
        } catch (Exception e) {
            warn("stateGet", key, e);
            return null;
        }
    }

    public void stateDelete(String key) {
        try {
            state.delete(key);
        } catch (Exception e) {
            warn("stateDelete", key, e);
        }
    }

    public boolean stateHasKey(String key) {
        try {
            return Boolean.TRUE.equals(state.hasKey(key));
        } catch (Exception e) {
            warn("stateHasKey", key, e);
            return false;
        }
    }

    public boolean stateExpire(String key, Duration timeout) {
        try {
            return Boolean.TRUE.equals(state.expire(key, timeout));
        } catch (Exception e) {
            warn("stateExpire", key, e);
            return false;
        }
    }

    public long stateIncrement(String key, long delta) {
        try {
            Long value = state.opsForValue().increment(key, delta);
            return value == null ? -1 : value;
        } catch (Exception e) {
            warn("stateIncrement", key, e);
            return -1;
        }
    }

    public void stateHashSet(String key, String field, String value) {
        try {
            state.opsForHash().put(key, field, value);
        } catch (Exception e) {
            warn("stateHashSet", key, e);
        }
    }

    public String stateHashGet(String key, String field) {
        try {
            Object value = state.opsForHash().get(key, field);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            warn("stateHashGet", key, e);
            return null;
        }
    }

    public void stateHashDelete(String key, String field) {
        try {
            state.opsForHash().delete(key, field);
        } catch (Exception e) {
            warn("stateHashDelete", key, e);
        }
    }

    public Map<String, String> stateHashValues(String key) {
        Map<String, String> result = new HashMap<>();
        try {
            Map<Object, Object> entries = state.opsForHash().entries(key);
            entries.forEach((k, v) -> result.put(String.valueOf(k), v == null ? null : String.valueOf(v)));
        } catch (Exception e) {
            warn("stateHashValues", key, e);
        }
        return result;
    }

    public long stateListRightPush(String key, String value) {
        try {
            Long size = state.opsForList().rightPush(key, value);
            return size == null ? -1 : size;
        } catch (Exception e) {
            warn("stateListRightPush", key, e);
            return -1;
        }
    }

    public String stateListLeftPop(String key) {
        try {
            return state.opsForList().leftPop(key);
        } catch (Exception e) {
            warn("stateListLeftPop", key, e);
            return null;
        }
    }

    public long stateListSize(String key) {
        try {
            Long size = state.opsForList().size(key);
            return size == null ? -1 : size;
        } catch (Exception e) {
            warn("stateListSize", key, e);
            return -1;
        }
    }

    public long stateListRemove(String key, long count, String value) {
        try {
            Long removed = state.opsForList().remove(key, count, value);
            return removed == null ? 0 : removed;
        } catch (Exception e) {
            warn("stateListRemove", key, e);
            return 0;
        }
    }

    public Set<String> stateSetMembers(String key) {
        try {
            Set<String> members = state.opsForSet().members(key);
            return members == null ? Collections.emptySet() : members;
        } catch (Exception e) {
            warn("stateSetMembers", key, e);
            return Collections.emptySet();
        }
    }

    public long stateSetAdd(String key, String... values) {
        try {
            Long added = state.opsForSet().add(key, values);
            return added == null ? 0 : added;
        } catch (Exception e) {
            warn("stateSetAdd", key, e);
            return 0;
        }
    }

    public long stateSetRemove(String key, String... values) {
        try {
            Long removed = state.opsForSet().remove(key, (Object[]) values);
            return removed == null ? 0 : removed;
        } catch (Exception e) {
            warn("stateSetRemove", key, e);
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // 通用
    // ------------------------------------------------------------------

    /**
     * state 库自增，首次写入时设置过期时间。
     */
    public long incrWithExpire(String key, Duration timeout) {
        try {
            Long value = state.opsForValue().increment(key, 1);
            if (value != null && value == 1L) {
                state.expire(key, timeout);
            }
            return value == null ? -1 : value;
        } catch (Exception e) {
            warn("incrWithExpire", key, e);
            return -1;
        }
    }

    /**
     * state 库尝试加锁，成功返回令牌，失败返回 null；Redis 异常时直接放行。
     */
    public String tryLock(String key, Duration timeout) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean success = state.opsForValue().setIfAbsent(key, token, timeout);
            return Boolean.TRUE.equals(success) ? token : null;
        } catch (Exception e) {
            warn("tryLock", key, e);
            return token;
        }
    }

    /**
     * 释放锁，Lua 比对令牌后删除。
     */
    public void unlock(String key, String token) {
        if (token == null) {
            return;
        }
        try {
            state.execute(UNLOCK_SCRIPT, Collections.singletonList(key), token);
        } catch (Exception e) {
            warn("unlock", key, e);
        }
    }

    /**
     * TTL 抖动，返回原值的 90%~110%。
     */
    public Duration jitter(Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return ttl;
        }
        double factor = 0.9D + ThreadLocalRandom.current().nextDouble(0.2D);
        long millis = Math.max(1L, (long) (ttl.toMillis() * factor));
        return Duration.ofMillis(millis);
    }

    private void warn(String action, String key, Exception e) {
        log.warn("Redis {} 失败，key={}，降级返回默认值：{}", action, key, e.getMessage());
    }
}
