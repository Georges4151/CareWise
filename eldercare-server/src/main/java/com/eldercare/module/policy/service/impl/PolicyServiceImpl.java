package com.eldercare.module.policy.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.policy.dto.PolicyQuery;
import com.eldercare.module.policy.entity.PolicyCategory;
import com.eldercare.module.policy.entity.PolicyFavorite;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.entity.PolicyReadLog;
import com.eldercare.module.policy.mapper.PolicyCategoryMapper;
import com.eldercare.module.policy.mapper.PolicyFavoriteMapper;
import com.eldercare.module.policy.mapper.PolicyInfoMapper;
import com.eldercare.module.policy.mapper.PolicyReadLogMapper;
import com.eldercare.module.policy.service.PolicyService;
import com.eldercare.module.policy.vo.PolicyCategoryTreeVO;
import com.eldercare.module.policy.vo.PolicyDetailVO;
import com.eldercare.module.policy.vo.PolicyFavoriteVO;
import com.eldercare.module.policy.vo.PolicyHistoryVO;
import com.eldercare.module.policy.vo.PolicySummaryVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 政策资讯（老人端）服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyServiceImpl implements PolicyService {

    /** 政策状态：已发布 */
    private static final int STATUS_PUBLISHED = 2;

    /** 分类树缓存 30 分钟，详情缓存 10 分钟 */
    private static final Duration TREE_TTL = Duration.ofMinutes(30);
    private static final Duration DETAIL_TTL = Duration.ofMinutes(10);

    private final PolicyCategoryMapper policyCategoryMapper;
    private final PolicyInfoMapper policyInfoMapper;
    private final PolicyFavoriteMapper policyFavoriteMapper;
    private final PolicyReadLogMapper policyReadLogMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    @Override
    public List<PolicyCategoryTreeVO> listCategories() {
        String key = RedisKeys.policyTree();
        String cached = redisUtil.get(key);
        if (StringUtils.hasText(cached)) {
            try {
                return objectMapper.readValue(cached, new TypeReference<List<PolicyCategoryTreeVO>>() {
                });
            } catch (Exception e) {
                log.warn("政策分类树缓存解析失败，回源查询：{}", e.getMessage());
            }
        }

        List<PolicyCategory> categories = policyCategoryMapper.selectList(new LambdaQueryWrapper<PolicyCategory>()
                .eq(PolicyCategory::getStatus, 1)
                .orderByAsc(PolicyCategory::getSort)
                .orderByAsc(PolicyCategory::getId));
        List<PolicyCategoryTreeVO> tree = buildTree(categories);
        writeCache(key, tree, TREE_TTL);
        return tree;
    }

    @Override
    public PageResult<PolicySummaryVO> pagePolicies(PolicyQuery query) {
        String keyword = query.getKeyword();
        String province = query.getProvince();

        LambdaQueryWrapper<PolicyInfo> wrapper = new LambdaQueryWrapper<PolicyInfo>()
                .eq(PolicyInfo::getStatus, STATUS_PUBLISHED)
                .eq(query.getCategoryId() != null, PolicyInfo::getCategoryId, query.getCategoryId())
                .ge(query.getStartDate() != null, PolicyInfo::getPublishDate, query.getStartDate())
                .le(query.getEndDate() != null, PolicyInfo::getPublishDate, query.getEndDate())
                // 指定省份时，全国政策（省份为空）同样可见
                .and(StringUtils.hasText(province), w -> w.eq(PolicyInfo::getProvince, province)
                        .or().isNull(PolicyInfo::getProvince))
                .and(StringUtils.hasText(keyword), w -> w.like(PolicyInfo::getTitle, keyword)
                        .or().like(PolicyInfo::getSummary, keyword))
                .orderByDesc(PolicyInfo::getPublishDate)
                .orderByDesc(PolicyInfo::getId);

        Page<PolicyInfo> page = new Page<>(query.getPage(), query.getSize());
        IPage<PolicyInfo> result = policyInfoMapper.selectPage(page, wrapper);
        List<PolicySummaryVO> records = result.getRecords().stream().map(PolicySummaryVO::from).toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public PolicyDetailVO getPolicyDetail(Long id) {
        String key = RedisKeys.policyDetail(id);
        String cached = redisUtil.get(key);
        if (StringUtils.hasText(cached)) {
            try {
                return objectMapper.readValue(cached, PolicyDetailVO.class);
            } catch (Exception e) {
                log.warn("政策详情缓存解析失败，回源查询：{}", e.getMessage());
            }
        }

        PolicyInfo policy = policyInfoMapper.selectById(id);
        if (policy == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在");
        }
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(policy.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR, "该政策暂未对外发布");
        }

        // 浏览量 +1（仅缓存未命中时计数，避免每次浏览都写库）
        policyInfoMapper.update(null, new LambdaUpdateWrapper<PolicyInfo>()
                .eq(PolicyInfo::getId, id)
                .setSql("view_count = view_count + 1"));

        recordRead(SecurityUtil.getUserId(), id);

        PolicyDetailVO vo = toDetail(policy);
        vo.setViewCount((policy.getViewCount() == null ? 0 : policy.getViewCount()) + 1);
        writeCache(key, vo, DETAIL_TTL);
        return vo;
    }

    @Override
    public List<PolicySummaryVO> listLatest(int limit) {
        int safeLimit = limit < 1 ? 5 : Math.min(limit, 20);
        Page<PolicyInfo> page = new Page<>(1, safeLimit);
        LambdaQueryWrapper<PolicyInfo> wrapper = new LambdaQueryWrapper<PolicyInfo>()
                .eq(PolicyInfo::getStatus, STATUS_PUBLISHED)
                .orderByDesc(PolicyInfo::getPublishDate)
                .orderByDesc(PolicyInfo::getId);
        return policyInfoMapper.selectPage(page, wrapper).getRecords().stream().map(PolicySummaryVO::from).toList();
    }

    @Override
    public void favorite(Long policyId) {
        Long userId = SecurityUtil.getUserId();
        PolicyInfo policy = policyInfoMapper.selectById(policyId);
        if (policy == null || !Integer.valueOf(STATUS_PUBLISHED).equals(policy.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在或未发布");
        }
        Long count = policyFavoriteMapper.selectCount(new LambdaQueryWrapper<PolicyFavorite>()
                .eq(PolicyFavorite::getUserId, userId)
                .eq(PolicyFavorite::getPolicyId, policyId));
        if (count != null && count > 0) {
            return;
        }
        PolicyFavorite favorite = new PolicyFavorite();
        favorite.setUserId(userId);
        favorite.setPolicyId(policyId);
        policyFavoriteMapper.insert(favorite);
    }

    @Override
    public void unfavorite(Long policyId) {
        Long userId = SecurityUtil.getUserId();
        policyFavoriteMapper.delete(new LambdaQueryWrapper<PolicyFavorite>()
                .eq(PolicyFavorite::getUserId, userId)
                .eq(PolicyFavorite::getPolicyId, policyId));
    }

    @Override
    public PageResult<PolicyFavoriteVO> pageFavorites(PageQuery query) {
        Long userId = SecurityUtil.getUserId();
        Page<PolicyFavorite> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<PolicyFavorite> wrapper = new LambdaQueryWrapper<PolicyFavorite>()
                .eq(PolicyFavorite::getUserId, userId)
                .orderByDesc(PolicyFavorite::getCreateTime)
                .orderByDesc(PolicyFavorite::getId);
        IPage<PolicyFavorite> result = policyFavoriteMapper.selectPage(page, wrapper);
        if (result.getRecords().isEmpty()) {
            return PageResult.of(Collections.<PolicyFavoriteVO>emptyList(), result.getTotal(),
                    result.getCurrent(), result.getSize());
        }

        List<Long> policyIds = result.getRecords().stream().map(PolicyFavorite::getPolicyId).distinct().toList();
        Map<Long, PolicyInfo> policyMap = loadPolicyMap(policyIds);
        List<PolicyFavoriteVO> records = new ArrayList<>();
        for (PolicyFavorite favorite : result.getRecords()) {
            PolicyInfo policy = policyMap.get(favorite.getPolicyId());
            if (policy == null) {
                continue;
            }
            records.add(new PolicyFavoriteVO(policy.getId(), policy.getTitle(), policy.getSummary(),
                    policy.getPublishDate(), policy.getProvince(), favorite.getCreateTime()));
        }
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public PageResult<PolicyHistoryVO> pageHistory(PageQuery query) {
        Long userId = SecurityUtil.getUserId();
        List<PolicyReadLog> logs = policyReadLogMapper.selectList(new LambdaQueryWrapper<PolicyReadLog>()
                .eq(PolicyReadLog::getUserId, userId)
                .orderByDesc(PolicyReadLog::getLastReadTime)
                .orderByDesc(PolicyReadLog::getCreateTime));

        // 同一政策只保留最近一次浏览
        Map<Long, PolicyReadLog> latest = new LinkedHashMap<>();
        for (PolicyReadLog readLog : logs) {
            latest.putIfAbsent(readLog.getPolicyId(), readLog);
        }
        if (latest.isEmpty()) {
            return PageResult.of(Collections.<PolicyHistoryVO>emptyList(), 0L,
                    query.getPage(), query.getSize());
        }

        Map<Long, PolicyInfo> policyMap = loadPolicyMap(new ArrayList<>(latest.keySet()));
        List<PolicyHistoryVO> all = new ArrayList<>();
        for (Map.Entry<Long, PolicyReadLog> entry : latest.entrySet()) {
            PolicyInfo policy = policyMap.get(entry.getKey());
            if (policy == null || !Integer.valueOf(STATUS_PUBLISHED).equals(policy.getStatus())) {
                continue;
            }
            PolicyReadLog readLog = entry.getValue();
            LocalDateTime readTime = readLog.getLastReadTime() != null
                    ? readLog.getLastReadTime() : readLog.getCreateTime();
            all.add(new PolicyHistoryVO(policy.getId(), policy.getTitle(), policy.getSummary(),
                    policy.getPublishDate(), readTime));
        }

        long total = all.size();
        long pageNo = query.getPage();
        long size = query.getSize();
        int from = (int) Math.min((pageNo - 1) * size, total);
        int to = (int) Math.min(from + size, total);
        List<PolicyHistoryVO> records = new ArrayList<>(all.subList(from, to));
        return PageResult.of(records, total, pageNo, size);
    }

    @Override
    public void clearHistory() {
        Long userId = SecurityUtil.getUserId();
        policyReadLogMapper.delete(new LambdaQueryWrapper<PolicyReadLog>()
                .eq(PolicyReadLog::getUserId, userId));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private List<PolicyCategoryTreeVO> buildTree(List<PolicyCategory> categories) {
        Map<Long, PolicyCategoryTreeVO> nodeMap = new HashMap<>();
        for (PolicyCategory category : categories) {
            PolicyCategoryTreeVO node = new PolicyCategoryTreeVO();
            node.setId(category.getId());
            node.setName(category.getName());
            node.setParentId(category.getParentId());
            nodeMap.put(category.getId(), node);
        }

        List<PolicyCategoryTreeVO> roots = new ArrayList<>();
        for (PolicyCategory category : categories) {
            PolicyCategoryTreeVO node = nodeMap.get(category.getId());
            Long parentId = category.getParentId();
            PolicyCategoryTreeVO parent = parentId == null || parentId == 0L ? null : nodeMap.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    private void recordRead(Long userId, Long policyId) {
        PolicyReadLog exist = policyReadLogMapper.selectOne(new LambdaQueryWrapper<PolicyReadLog>()
                .eq(PolicyReadLog::getUserId, userId)
                .eq(PolicyReadLog::getPolicyId, policyId)
                .orderByDesc(PolicyReadLog::getLastReadTime)
                .last("limit 1"));
        LocalDateTime now = LocalDateTime.now();
        if (exist == null) {
            PolicyReadLog readLog = new PolicyReadLog();
            readLog.setUserId(userId);
            readLog.setPolicyId(policyId);
            readLog.setReadCount(1);
            readLog.setLastReadTime(now);
            policyReadLogMapper.insert(readLog);
            return;
        }
        PolicyReadLog update = new PolicyReadLog();
        update.setId(exist.getId());
        update.setReadCount((exist.getReadCount() == null ? 0 : exist.getReadCount()) + 1);
        update.setLastReadTime(now);
        policyReadLogMapper.updateById(update);
    }

    private Map<Long, PolicyInfo> loadPolicyMap(List<Long> policyIds) {
        if (policyIds == null || policyIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, PolicyInfo> map = new HashMap<>();
        for (PolicyInfo policy : policyInfoMapper.selectBatchIds(policyIds)) {
            map.put(policy.getId(), policy);
        }
        return map;
    }

    private PolicyDetailVO toDetail(PolicyInfo policy) {
        PolicyDetailVO vo = new PolicyDetailVO();
        vo.setId(policy.getId());
        vo.setTitle(policy.getTitle());
        vo.setCategoryId(policy.getCategoryId());
        if (policy.getCategoryId() != null) {
            PolicyCategory category = policyCategoryMapper.selectById(policy.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }
        vo.setProvince(policy.getProvince());
        vo.setCity(policy.getCity());
        vo.setPublishOrg(policy.getPublishOrg());
        vo.setPublishDate(policy.getPublishDate());
        vo.setEffectiveDate(policy.getEffectiveDate());
        vo.setSummary(policy.getSummary());
        vo.setContent(policy.getContent());
        vo.setInterpret(policy.getInterpret());
        vo.setSourceUrl(policy.getSourceUrl());
        vo.setViewCount(policy.getViewCount());
        return vo;
    }

    private void writeCache(String key, Object value, Duration ttl) {
        try {
            redisUtil.set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("写入缓存失败，key={}：{}", key, e.getMessage());
        }
    }
}
