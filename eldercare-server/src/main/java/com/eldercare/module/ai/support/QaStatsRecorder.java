package com.eldercare.module.ai.support;

import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;

/**
 * 问答统计计数器。
 * <p>key 形如 ec:stats:qa:2026-11-25:qa，使用 Redis 原子自增，写后统一续期 8 天。</p>
 */
@Component
@RequiredArgsConstructor
public class QaStatsRecorder {

    /** 计数 key 保留 8 天，覆盖周同比查询 */
    private static final Duration TTL = Duration.ofDays(8);

    private final RedisUtil redisUtil;

    /**
     * 自增指定统计字段。
     */
    public void increment(String field, long delta) {
        String key = RedisKeys.statsQa(LocalDate.now().toString()) + ":" + field;
        redisUtil.increment(key, delta);
        redisUtil.expire(key, TTL);
    }

    /** 问答总量 */
    public void qa() {
        increment("qa", 1L);
    }

    /** AI 回答量 */
    public void ai() {
        increment("ai", 1L);
    }

    /** 人工接入量 */
    public void human() {
        increment("human", 1L);
    }

    /** 转人工请求量 */
    public void transfer() {
        increment("transfer", 1L);
    }

    /** 知识命中量 */
    public void hit() {
        increment("hit", 1L);
    }

    /** 评分累计与评分次数 */
    public void rating(int score) {
        increment("ratingSum", score);
        increment("ratingCount", 1L);
    }
}
