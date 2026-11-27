package com.eldercare.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.mapper.PolicyInfoMapper;
import com.eldercare.module.system.entity.StatsDaily;
import com.eldercare.module.system.mapper.StatsDailyMapper;
import com.eldercare.module.system.service.StatsService;
import com.eldercare.module.system.vo.HotPolicyVO;
import com.eldercare.module.system.vo.HotQuestionVO;
import com.eldercare.module.system.vo.StatsOverviewVO;
import com.eldercare.module.system.vo.StatsTrendVO;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 统计报表服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final String ROLE_ELDERLY = "ELDERLY";
    private static final String ROLE_AGENT = "AGENT";
    private static final String STATS_KEY_PREFIX = "ec:stats:qa:";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;
    private static final int MAX_TREND_DAYS = 366;

    private final StatsDailyMapper statsDailyMapper;
    private final SysUserMapper sysUserMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final PolicyInfoMapper policyInfoMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final RedisUtil redisUtil;

    @Override
    public StatsOverviewVO overview() {
        LocalDate today = LocalDate.now();
        StatsDaily daily = findDaily(today);

        long qaRedis = readCounter(today, "qa");
        long aiRedis = readCounter(today, "ai");
        long humanRedis = readCounter(today, "human");
        long transferRedis = readCounter(today, "transfer");
        long hitRedis = readCounter(today, "hit");
        long ratingSum = readCounter(today, "ratingSum");
        long ratingCount = readCounter(today, "ratingCount");

        long todayQa = qaRedis > 0 ? qaRedis : (daily == null ? 0L : nvl(daily.getQaCount()));
        long todayAi = aiRedis > 0 ? aiRedis : (daily == null ? 0L : nvl(daily.getAiCount()));
        long todayHuman = humanRedis > 0 ? humanRedis : (daily == null ? 0L : nvl(daily.getHumanCount()));
        long todayTransfer = transferRedis > 0 ? transferRedis : (daily == null ? 0L : nvl(daily.getTransferCount()));

        BigDecimal hitRate;
        if (qaRedis > 0) {
            hitRate = percentage(hitRedis, qaRedis);
        } else if (daily != null && daily.getHitRate() != null) {
            hitRate = scale(daily.getHitRate().multiply(BigDecimal.valueOf(100)));
        } else {
            hitRate = zero();
        }

        BigDecimal avgRating;
        if (ratingCount > 0) {
            avgRating = BigDecimal.valueOf(ratingSum)
                    .divide(BigDecimal.valueOf(ratingCount), 2, RoundingMode.HALF_UP);
        } else if (daily != null) {
            avgRating = scale(daily.getAvgRating());
        } else {
            avgRating = zero();
        }

        long userTotal = nvl(sysUserMapper.selectCount(new LambdaQueryWrapper<>()));
        long elderlyTotal = nvl(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, ROLE_ELDERLY)));
        long agentTotal = nvl(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, ROLE_AGENT)));
        long policyTotal = nvl(policyInfoMapper.selectCount(new LambdaQueryWrapper<PolicyInfo>()
                .eq(PolicyInfo::getStatus, 2)));
        long knowledgeTotal = nvl(qaKnowledgeMapper.selectCount(new LambdaQueryWrapper<QaKnowledge>()
                .eq(QaKnowledge::getStatus, 1)
                .eq(QaKnowledge::getAuditStatus, 1)));
        long waitingCount = nvl(chatSessionMapper.selectCount(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getStatus, 0)));
        long servingCount = nvl(chatSessionMapper.selectCount(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getStatus, 2)));

        return StatsOverviewVO.builder()
                .todayQa(todayQa)
                .todayAi(todayAi)
                .todayHuman(todayHuman)
                .todayTransfer(todayTransfer)
                .hitRate(hitRate)
                .avgRating(avgRating)
                .userTotal(userTotal)
                .elderlyTotal(elderlyTotal)
                .agentTotal(agentTotal)
                .policyTotal(policyTotal)
                .knowledgeTotal(knowledgeTotal)
                .waitingCount(waitingCount)
                .servingCount(servingCount)
                .build();
    }

    @Override
    public List<StatsTrendVO> trend(String type, LocalDate startDate, LocalDate endDate) {
        String trendType = StringUtils.hasText(type) ? type.trim().toLowerCase() : "day";
        if (!"day".equals(trendType) && !"week".equals(trendType) && !"month".equals(trendType)) {
            throw new BizException(ResultCode.PARAM_ERROR, "type 只能是 day/week/month");
        }

        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        LocalDate start = startDate;
        if (start == null) {
            if ("week".equals(trendType)) {
                start = end.minusWeeks(7);
            } else if ("month".equals(trendType)) {
                start = end.minusMonths(5);
            } else {
                start = end.minusDays(6);
            }
        }
        if (start.isAfter(end)) {
            throw new BizException(ResultCode.PARAM_ERROR, "开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_TREND_DAYS) {
            throw new BizException(ResultCode.PARAM_ERROR, "查询时间范围不能超过366天");
        }

        List<StatsDaily> rows = statsDailyMapper.selectList(new LambdaQueryWrapper<StatsDaily>()
                .ge(StatsDaily::getStatDate, start)
                .le(StatsDaily::getStatDate, end)
                .orderByAsc(StatsDaily::getStatDate));

        if ("day".equals(trendType)) {
            Map<LocalDate, StatsDaily> dateMap = rows.stream()
                    .collect(Collectors.toMap(StatsDaily::getStatDate, row -> row, (a, b) -> a));
            List<StatsTrendVO> result = new ArrayList<>();
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                result.add(toTrendVO(date, dateMap.get(date)));
            }
            return result;
        }

        Map<LocalDate, List<StatsDaily>> buckets = new TreeMap<>();
        for (StatsDaily row : rows) {
            LocalDate key = "week".equals(trendType)
                    ? row.getStatDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    : row.getStatDate().withDayOfMonth(1);
            buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        LocalDate cursor = "week".equals(trendType)
                ? start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                : start.withDayOfMonth(1);
        LocalDate last = "week".equals(trendType)
                ? end.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                : end.withDayOfMonth(1);

        List<StatsTrendVO> result = new ArrayList<>();
        int guard = 0;
        while (!cursor.isAfter(last) && guard++ < MAX_TREND_DAYS) {
            result.add(averageVO(cursor, buckets.get(cursor)));
            cursor = "week".equals(trendType) ? cursor.plusWeeks(1) : cursor.plusMonths(1);
        }
        return result;
    }

    @Override
    public List<HotQuestionVO> hotQuestions(Integer limit) {
        int topN = normalizeLimit(limit);

        List<QaKnowledge> hotList = qaKnowledgeMapper.selectList(new LambdaQueryWrapper<QaKnowledge>()
                .eq(QaKnowledge::getStatus, 1)
                .orderByDesc(QaKnowledge::getHitCount)
                .orderByDesc(QaKnowledge::getId)
                .last("limit " + topN));

        Map<String, HotQuestionVO> merged = new LinkedHashMap<>();
        for (QaKnowledge knowledge : hotList) {
            if (!StringUtils.hasText(knowledge.getQuestion())) {
                continue;
            }
            String question = knowledge.getQuestion().trim();
            merged.putIfAbsent(question, new HotQuestionVO(question, nvl(knowledge.getHitCount())));
        }

        if (merged.size() < topN) {
            fillQuestionsFromMessages(merged, topN);
        }
        return new ArrayList<>(merged.values());
    }

    @Override
    public List<HotPolicyVO> hotPolicies(Integer limit) {
        int topN = normalizeLimit(limit);
        List<PolicyInfo> list = policyInfoMapper.selectList(new LambdaQueryWrapper<PolicyInfo>()
                .select(PolicyInfo::getId, PolicyInfo::getTitle, PolicyInfo::getViewCount)
                .eq(PolicyInfo::getStatus, 2)
                .orderByDesc(PolicyInfo::getViewCount)
                .orderByDesc(PolicyInfo::getId)
                .last("limit " + topN));

        return list.stream()
                .map(policy -> new HotPolicyVO(policy.getId(), policy.getTitle(),
                        policy.getViewCount() == null ? 0 : policy.getViewCount()))
                .collect(Collectors.toList());
    }

    /**
     * 知识命中不足时，用用户消息内容补齐热门问题。
     */
    private void fillQuestionsFromMessages(Map<String, HotQuestionVO> merged, int topN) {
        try {
            QueryWrapper<ChatMessage> wrapper = new QueryWrapper<>();
            wrapper.select("content AS content", "COUNT(*) AS cnt")
                    .eq("sender_type", 1)
                    .isNotNull("content")
                    .ne("content", "")
                    .groupBy("content")
                    .orderByDesc("cnt")
                    .last("limit " + Math.max(topN * 3, 20));
            List<Map<String, Object>> rows = chatMessageMapper.selectMaps(wrapper);
            for (Map<String, Object> row : rows) {
                String content = mapValue(row, "content");
                if (!StringUtils.hasText(content)) {
                    continue;
                }
                String question = content.trim();
                if (question.length() > 100 || merged.containsKey(question)) {
                    continue;
                }
                merged.put(question, new HotQuestionVO(question, parseLong(mapValue(row, "cnt"))));
                if (merged.size() >= topN) {
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("从会话消息汇总热门问题失败：{}", e.getMessage());
        }
    }

    private StatsDaily findDaily(LocalDate date) {
        try {
            return statsDailyMapper.selectOne(new LambdaQueryWrapper<StatsDaily>()
                    .eq(StatsDaily::getStatDate, date)
                    .last("limit 1"));
        } catch (Exception e) {
            log.warn("查询每日统计失败：{}", e.getMessage());
            return null;
        }
    }

    private long readCounter(LocalDate date, String field) {
        String key = STATS_KEY_PREFIX + date.format(DATE_FORMATTER) + ":" + field;
        return parseLong(redisUtil.get(key));
    }

    private StatsTrendVO toTrendVO(LocalDate date, StatsDaily row) {
        if (row == null) {
            return new StatsTrendVO(date.format(DATE_FORMATTER), 0L, 0L, 0L, 0L, zero(), zero());
        }
        return new StatsTrendVO(date.format(DATE_FORMATTER),
                nvl(row.getQaCount()), nvl(row.getAiCount()), nvl(row.getHumanCount()),
                nvl(row.getTransferCount()), hitRatePercent(row), scale(row.getAvgRating()));
    }

    /**
     * 按周/月聚合求平均，数据缺口补 0。
     */
    private StatsTrendVO averageVO(LocalDate label, List<StatsDaily> rows) {
        if (rows == null || rows.isEmpty()) {
            return new StatsTrendVO(label.format(DATE_FORMATTER), 0L, 0L, 0L, 0L, zero(), zero());
        }
        long qa = 0L;
        long ai = 0L;
        long human = 0L;
        long transfer = 0L;
        BigDecimal hitSum = BigDecimal.ZERO;
        BigDecimal ratingSum = BigDecimal.ZERO;
        for (StatsDaily row : rows) {
            qa += nvl(row.getQaCount());
            ai += nvl(row.getAiCount());
            human += nvl(row.getHumanCount());
            transfer += nvl(row.getTransferCount());
            if (row.getHitRate() != null) {
                hitSum = hitSum.add(row.getHitRate().multiply(BigDecimal.valueOf(100)));
            }
            if (row.getAvgRating() != null) {
                ratingSum = ratingSum.add(row.getAvgRating());
            }
        }
        long count = rows.size();
        return new StatsTrendVO(label.format(DATE_FORMATTER),
                Math.round((double) qa / count),
                Math.round((double) ai / count),
                Math.round((double) human / count),
                Math.round((double) transfer / count),
                hitSum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP),
                ratingSum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP));
    }

    private BigDecimal hitRatePercent(StatsDaily row) {
        if (row.getHitRate() == null) {
            return zero();
        }
        return scale(row.getHitRate().multiply(BigDecimal.valueOf(100)));
    }

    private BigDecimal percentage(long hit, long total) {
        if (total <= 0) {
            return zero();
        }
        return BigDecimal.valueOf(hit)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? zero() : value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private long nvl(Long value) {
        return value == null ? 0L : value;
    }

    private long nvl(Integer value) {
        return value == null ? 0L : value.longValue();
    }

    private long parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private String mapValue(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue() == null ? null : String.valueOf(entry.getValue());
            }
        }
        return null;
    }
}
