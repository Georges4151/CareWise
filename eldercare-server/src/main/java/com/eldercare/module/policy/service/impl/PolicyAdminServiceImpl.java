package com.eldercare.module.policy.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.knowledge.entity.KnowledgeCategory;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.policy.dto.CrawlTaskDTO;
import com.eldercare.module.policy.dto.DraftAdoptDTO;
import com.eldercare.module.policy.dto.DraftQuery;
import com.eldercare.module.policy.dto.PolicyAdminQuery;
import com.eldercare.module.policy.dto.PolicyAuditDTO;
import com.eldercare.module.policy.dto.PolicyItemDTO;
import com.eldercare.module.policy.entity.CrawlLog;
import com.eldercare.module.policy.entity.CrawlTask;
import com.eldercare.module.policy.entity.PolicyCategory;
import com.eldercare.module.policy.entity.PolicyDraft;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.mapper.CrawlLogMapper;
import com.eldercare.module.policy.mapper.CrawlTaskMapper;
import com.eldercare.module.policy.mapper.PolicyCategoryMapper;
import com.eldercare.module.policy.mapper.PolicyDraftMapper;
import com.eldercare.module.policy.mapper.PolicyInfoMapper;
import com.eldercare.module.policy.service.PolicyAdminService;
import com.eldercare.module.policy.vo.PolicySummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 政策管理（后台）服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyAdminServiceImpl implements PolicyAdminService {

    /** 政策状态：0草稿 1待审核 2已发布 3已下架 */
    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_PUBLISHED = 2;
    private static final int STATUS_OFFLINE = 3;

    /** 来源类型：1人工录入 2爬虫抓取 */
    private static final int SOURCE_MANUAL = 1;
    private static final int SOURCE_CRAWL = 2;

    /** 草稿处理状态：0未处理 1已入库 2已忽略 */
    private static final int DRAFT_PENDING = 0;
    private static final int DRAFT_ADOPTED = 1;

    /** 政策分类映射不到知识分类时的兜底分类 */
    private static final long DEFAULT_KNOWLEDGE_CATEGORY_ID = 1L;
    private static final long DEFAULT_POLICY_CATEGORY_ID = 1L;

    private static final int CRAWL_TIMEOUT_MS = 10_000;
    private static final int CRAWL_CONTENT_MAX_LENGTH = 2000;
    private static final int CRAWL_TITLE_MAX_LENGTH = 500;
    private static final String CRAWL_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";

    private static final Pattern DATE_PATTERN_DASH = Pattern.compile("(\\d{4}-\\d{1,2}-\\d{1,2})");
    private static final Pattern DATE_PATTERN_CN = Pattern.compile("(\\d{4}年\\d{1,2}月\\d{1,2}日)");
    private static final DateTimeFormatter DATE_FORMAT_DASH = DateTimeFormatter.ofPattern("yyyy-M-d");
    private static final DateTimeFormatter DATE_FORMAT_CN = DateTimeFormatter.ofPattern("yyyy年M月d日");

    /** 标题分词时剔除的常见虚词 */
    private static final String[] KEYWORD_STOP_WORDS = {"关于", "印发", "的通知", "通知", "公告", "的"};

    private final PolicyInfoMapper policyInfoMapper;
    private final PolicyCategoryMapper policyCategoryMapper;
    private final PolicyDraftMapper policyDraftMapper;
    private final CrawlTaskMapper crawlTaskMapper;
    private final CrawlLogMapper crawlLogMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final KnowledgeCategoryMapper knowledgeCategoryMapper;
    private final RedisUtil redisUtil;

    @Override
    public PageResult<PolicySummaryVO> pageItems(PolicyAdminQuery query) {
        String keyword = query.getKeyword();
        LambdaQueryWrapper<PolicyInfo> wrapper = new LambdaQueryWrapper<PolicyInfo>()
                .eq(query.getStatus() != null, PolicyInfo::getStatus, query.getStatus())
                .eq(query.getCategoryId() != null, PolicyInfo::getCategoryId, query.getCategoryId())
                .and(StringUtils.hasText(keyword), w -> w.like(PolicyInfo::getTitle, keyword)
                        .or().like(PolicyInfo::getSummary, keyword))
                .orderByDesc(PolicyInfo::getCreateTime)
                .orderByDesc(PolicyInfo::getId);
        Page<PolicyInfo> page = new Page<>(query.getPage(), query.getSize());
        IPage<PolicyInfo> result = policyInfoMapper.selectPage(page, wrapper);
        List<PolicySummaryVO> records = result.getRecords().stream().map(PolicySummaryVO::from).toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public PolicyInfo getItem(Long id) {
        PolicyInfo policy = policyInfoMapper.selectById(id);
        if (policy == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在");
        }
        return policy;
    }

    @Override
    public Long createItem(PolicyItemDTO dto) {
        PolicyInfo policy = new PolicyInfo();
        policy.setTitle(dto.getTitle().trim());
        policy.setCategoryId(dto.getCategoryId());
        policy.setProvince(dto.getProvince());
        policy.setCity(dto.getCity());
        policy.setPublishOrg(dto.getPublishOrg());
        policy.setPublishDate(dto.getPublishDate());
        policy.setEffectiveDate(dto.getEffectiveDate());
        policy.setSummary(dto.getSummary());
        policy.setContent(dto.getContent());
        policy.setInterpret(dto.getInterpret());
        policy.setSourceUrl(dto.getSourceUrl());
        policy.setSourceType(SOURCE_MANUAL);
        policy.setStatus(dto.getStatus() == null ? STATUS_DRAFT : dto.getStatus());
        policy.setViewCount(0);
        policyInfoMapper.insert(policy);
        return policy.getId();
    }

    @Override
    public void updateItem(Long id, PolicyItemDTO dto) {
        PolicyInfo exist = policyInfoMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在");
        }
        Integer status = exist.getStatus();
        boolean editable = status != null
                && (status == STATUS_DRAFT || status == STATUS_PENDING || status == STATUS_OFFLINE);
        if (!editable) {
            throw new BizException(ResultCode.POLICY_STATUS_INVALID, "已发布政策不可编辑，请先下架");
        }

        PolicyInfo update = new PolicyInfo();
        update.setId(id);
        update.setTitle(dto.getTitle().trim());
        update.setCategoryId(dto.getCategoryId());
        update.setProvince(dto.getProvince());
        update.setCity(dto.getCity());
        update.setPublishOrg(dto.getPublishOrg());
        update.setPublishDate(dto.getPublishDate());
        update.setEffectiveDate(dto.getEffectiveDate());
        update.setSummary(dto.getSummary());
        update.setContent(dto.getContent());
        update.setInterpret(dto.getInterpret());
        update.setSourceUrl(dto.getSourceUrl());
        // 编辑时仅允许在草稿 / 待审核之间流转，发布与下架必须走审核、下架接口
        if (dto.getStatus() != null && (dto.getStatus() == STATUS_DRAFT || dto.getStatus() == STATUS_PENDING)) {
            update.setStatus(dto.getStatus());
        }
        policyInfoMapper.updateById(update);
        redisUtil.delete(RedisKeys.policyDetail(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, PolicyAuditDTO dto) {
        if (dto.getPass() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择审核结果");
        }
        PolicyInfo policy = policyInfoMapper.selectById(id);
        if (policy == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(policy.getStatus())) {
            throw new BizException(ResultCode.POLICY_STATUS_INVALID, "仅待审核政策可执行审核");
        }

        Long adminId = SecurityUtil.getUserId();
        PolicyInfo update = new PolicyInfo();
        update.setId(id);
        if (dto.getPass()) {
            update.setStatus(STATUS_PUBLISHED);
            update.setAuditBy(adminId);
            update.setAuditTime(LocalDateTime.now());
            policyInfoMapper.updateById(update);
            createKnowledge(policy);
        } else {
            update.setStatus(STATUS_DRAFT);
            String summary = appendRejectReason(policy.getSummary(), dto.getReason());
            if (summary != null) {
                update.setSummary(summary);
            }
            policyInfoMapper.updateById(update);
            log.info("政策审核驳回，policyId={}，操作人={}，原因={}", id, adminId, dto.getReason());
        }
        redisUtil.delete(RedisKeys.policyDetail(id));
    }

    @Override
    public void offline(Long id) {
        PolicyInfo policy = policyInfoMapper.selectById(id);
        if (policy == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "政策不存在");
        }
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(policy.getStatus())) {
            throw new BizException(ResultCode.POLICY_STATUS_INVALID, "仅已发布政策可下架");
        }
        PolicyInfo update = new PolicyInfo();
        update.setId(id);
        update.setStatus(STATUS_OFFLINE);
        policyInfoMapper.updateById(update);
        redisUtil.delete(RedisKeys.policyDetail(id));
    }

    @Override
    public List<CrawlTask> listTasks() {
        return crawlTaskMapper.selectList(new LambdaQueryWrapper<CrawlTask>()
                .orderByDesc(CrawlTask::getId));
    }

    @Override
    public Long createTask(CrawlTaskDTO dto) {
        CrawlTask task = new CrawlTask();
        task.setTaskName(dto.getTaskName().trim());
        task.setTargetUrl(dto.getTargetUrl().trim());
        task.setListSelector(dto.getListSelector());
        task.setDetailSelector(dto.getDetailSelector());
        task.setCronExpr(dto.getCronExpr());
        task.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        crawlTaskMapper.insert(task);
        return task.getId();
    }

    @Override
    public void updateTask(Long id, CrawlTaskDTO dto) {
        CrawlTask exist = crawlTaskMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "抓取任务不存在");
        }
        CrawlTask update = new CrawlTask();
        update.setId(id);
        update.setTaskName(dto.getTaskName().trim());
        update.setTargetUrl(dto.getTargetUrl().trim());
        update.setListSelector(dto.getListSelector());
        update.setDetailSelector(dto.getDetailSelector());
        update.setCronExpr(dto.getCronExpr());
        update.setStatus(dto.getStatus());
        crawlTaskMapper.updateById(update);
    }

    @Override
    public void deleteTask(Long id) {
        CrawlTask exist = crawlTaskMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "抓取任务不存在");
        }
        crawlTaskMapper.deleteById(id);
    }

    @Override
    public Map<String, Object> runTask(Long id) {
        CrawlTask task = crawlTaskMapper.selectById(id);
        if (task == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "抓取任务不存在");
        }
        if (!StringUtils.hasText(task.getTargetUrl())) {
            throw new BizException(ResultCode.BIZ_ERROR, "抓取任务未配置目标地址");
        }

        LocalDateTime startTime = LocalDateTime.now();
        try {
            Document document = Jsoup.connect(task.getTargetUrl())
                    .userAgent(CRAWL_USER_AGENT)
                    .timeout(CRAWL_TIMEOUT_MS)
                    .followRedirects(true)
                    .get();

            String title = extractTitle(document);
            String content = extractContent(document);
            LocalDate publishDate = extractPublishDate(document.text());

            PolicyDraft draft = new PolicyDraft();
            draft.setTaskId(id);
            draft.setRawTitle(truncate(title, CRAWL_TITLE_MAX_LENGTH));
            draft.setRawContent(content);
            draft.setRawUrl(task.getTargetUrl());
            draft.setFetchTime(startTime);
            draft.setHandleStatus(DRAFT_PENDING);
            // 草稿表没有发布日期字段，将识别到的发布时间作为提示写入 AI 摘要，供采纳时参考
            if (publishDate != null) {
                draft.setAiSummary("【发布时间】" + publishDate);
            }
            policyDraftMapper.insert(draft);

            long costMs = Duration.between(startTime, LocalDateTime.now()).toMillis();
            saveCrawlLog(id, 1, 0, null, startTime);
            updateTaskResult(id, startTime, "成功，抓取 1 条，耗时 " + costMs + "ms");

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("draftId", draft.getId());
            result.put("title", draft.getRawTitle());
            result.put("publishDate", publishDate == null ? null : publishDate.toString());
            result.put("costMs", costMs);
            return result;
        } catch (Exception e) {
            String reason = StringUtils.hasText(e.getMessage()) ? e.getMessage() : e.getClass().getSimpleName();
            log.warn("政策抓取失败，taskId={}，地址={}：{}", id, task.getTargetUrl(), reason);
            saveCrawlLog(id, 0, 1, truncate("抓取失败：" + reason, 500), startTime);
            updateTaskResult(id, startTime, truncate("失败：" + reason, 500));
            throw new BizException(ResultCode.BIZ_ERROR, "抓取失败：" + truncate(reason, 200));
        }
    }

    @Override
    public PageResult<PolicyDraft> pageDrafts(DraftQuery query) {
        Page<PolicyDraft> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<PolicyDraft> wrapper = new LambdaQueryWrapper<PolicyDraft>()
                .eq(query.getStatus() != null, PolicyDraft::getHandleStatus, query.getStatus())
                .orderByDesc(PolicyDraft::getFetchTime)
                .orderByDesc(PolicyDraft::getId);
        return PageResult.of(policyDraftMapper.selectPage(page, wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long adoptDraft(Long id, DraftAdoptDTO dto) {
        PolicyDraft draft = policyDraftMapper.selectById(id);
        if (draft == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "抓取草稿不存在");
        }
        if (Integer.valueOf(DRAFT_ADOPTED).equals(draft.getHandleStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR, "该草稿已采纳，请勿重复操作");
        }

        Long categoryId = dto == null ? null : dto.getCategoryId();
        if (categoryId == null) {
            categoryId = resolveCategoryId(draft.getSuggestedCategory());
        }

        String title = StringUtils.hasText(draft.getRawTitle()) ? draft.getRawTitle() : "未命名政策";
        String summary = StringUtils.hasText(draft.getAiSummary()) ? draft.getAiSummary() : draft.getRawContent();

        PolicyInfo policy = new PolicyInfo();
        policy.setTitle(truncate(title, 200));
        policy.setCategoryId(categoryId);
        policy.setSummary(truncate(summary, 500));
        policy.setContent(draft.getRawContent());
        policy.setInterpret(dto == null ? null : dto.getInterpret());
        policy.setSourceUrl(draft.getRawUrl());
        policy.setSourceType(SOURCE_CRAWL);
        policy.setStatus(STATUS_DRAFT);
        policy.setViewCount(0);
        policyInfoMapper.insert(policy);

        PolicyDraft update = new PolicyDraft();
        update.setId(id);
        update.setHandleStatus(DRAFT_ADOPTED);
        update.setHandleBy(SecurityUtil.getUserId());
        update.setPolicyId(policy.getId());
        policyDraftMapper.updateById(update);
        return policy.getId();
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /**
     * 审核通过后，把政策摘要/解读沉淀为一条知识条目（来源=政策抽取）。
     */
    private void createKnowledge(PolicyInfo policy) {
        QaKnowledge knowledge = new QaKnowledge();
        knowledge.setCategoryId(mapKnowledgeCategoryId(policy.getCategoryId()));
        knowledge.setQuestion(truncate(policy.getTitle(), 500));
        String answer = StringUtils.hasText(policy.getInterpret()) ? policy.getInterpret() : policy.getSummary();
        if (!StringUtils.hasText(answer)) {
            answer = policy.getTitle();
        }
        knowledge.setAnswer(answer);
        knowledge.setKeywords(buildKeywords(policy.getTitle()));
        knowledge.setRefPolicyId(policy.getId());
        knowledge.setSourceType(2);
        knowledge.setStatus(1);
        knowledge.setAuditStatus(1);
        knowledge.setHitCount(0);
        knowledge.setVecStatus(0);
        qaKnowledgeMapper.insert(knowledge);
        log.info("政策审核通过并生成知识条目，policyId={}，knowledgeId={}", policy.getId(), knowledge.getId());
    }

    /**
     * 政策分类按名称映射到知识分类，匹配不到时使用默认分类。
     */
    private Long mapKnowledgeCategoryId(Long policyCategoryId) {
        if (policyCategoryId != null) {
            PolicyCategory category = policyCategoryMapper.selectById(policyCategoryId);
            if (category != null && StringUtils.hasText(category.getName())) {
                KnowledgeCategory knowledgeCategory = knowledgeCategoryMapper.selectOne(
                        new LambdaQueryWrapper<KnowledgeCategory>()
                                .eq(KnowledgeCategory::getName, category.getName())
                                .last("limit 1"));
                if (knowledgeCategory != null) {
                    return knowledgeCategory.getId();
                }
            }
        }
        return DEFAULT_KNOWLEDGE_CATEGORY_ID;
    }

    /**
     * 标题分词简化：去标点、去常见虚词后按空格切分为逗号分隔的关键词。
     */
    private String buildKeywords(String title) {
        if (!StringUtils.hasText(title)) {
            return "";
        }
        String cleaned = title.replaceAll("[\\p{Punct}\\s，。、“”‘’：；！？、（）《》【】]", "");
        for (String stopWord : KEYWORD_STOP_WORDS) {
            cleaned = cleaned.replace(stopWord, " ");
        }
        cleaned = cleaned.trim().replaceAll("\\s+", ",");
        return truncate(cleaned, 100);
    }

    private String appendRejectReason(String summary, String reason) {
        if (!StringUtils.hasText(reason)) {
            return summary;
        }
        String suffix = "【驳回原因】" + reason.trim();
        String base = summary == null ? "" : summary.trim();
        String result = base.isEmpty() ? suffix : base + " " + suffix;
        return truncate(result, 500);
    }

    private String extractTitle(Document document) {
        String title = document.title();
        if (!StringUtils.hasText(title)) {
            Element h1 = document.selectFirst("h1");
            title = h1 == null ? "" : h1.text();
        }
        return StringUtils.hasText(title) ? title.trim() : "未命名政策";
    }

    private String extractContent(Document document) {
        Element element = document.selectFirst("article");
        if (element == null) {
            element = document.selectFirst(".content");
        }
        if (element == null) {
            element = document.selectFirst("#content");
        }
        String text;
        if (element != null) {
            text = element.text();
        } else if (document.body() != null) {
            text = document.body().text();
        } else {
            text = document.text();
        }
        return truncate(text, CRAWL_CONTENT_MAX_LENGTH);
    }

    /**
     * 从页面文本中提取发布日期，支持 yyyy-MM-dd 与 yyyy年MM月dd日 两种写法。
     */
    private LocalDate extractPublishDate(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String limited = text.length() > 5000 ? text.substring(0, 5000) : text;
        Matcher dashMatcher = DATE_PATTERN_DASH.matcher(limited);
        if (dashMatcher.find()) {
            try {
                return LocalDate.parse(dashMatcher.group(1), DATE_FORMAT_DASH);
            } catch (Exception e) {
                log.debug("发布日期解析失败：{}", dashMatcher.group(1));
            }
        }
        Matcher cnMatcher = DATE_PATTERN_CN.matcher(limited);
        if (cnMatcher.find()) {
            try {
                return LocalDate.parse(cnMatcher.group(1), DATE_FORMAT_CN);
            } catch (Exception e) {
                log.debug("发布日期解析失败：{}", cnMatcher.group(1));
            }
        }
        return null;
    }

    private void saveCrawlLog(Long taskId, int successCount, int failCount, String errorMsg, LocalDateTime runTime) {
        CrawlLog crawlLog = new CrawlLog();
        crawlLog.setTaskId(taskId);
        crawlLog.setRunTime(runTime);
        crawlLog.setSuccessCount(successCount);
        crawlLog.setFailCount(failCount);
        crawlLog.setErrorMsg(errorMsg);
        crawlLogMapper.insert(crawlLog);
    }

    private void updateTaskResult(Long taskId, LocalDateTime runTime, String result) {
        CrawlTask update = new CrawlTask();
        update.setId(taskId);
        update.setLastRunTime(runTime);
        update.setLastResult(truncate(result, 500));
        crawlTaskMapper.updateById(update);
    }

    private Long resolveCategoryId(String suggestedCategory) {
        if (StringUtils.hasText(suggestedCategory)) {
            PolicyCategory category = policyCategoryMapper.selectOne(new LambdaQueryWrapper<PolicyCategory>()
                    .eq(PolicyCategory::getName, suggestedCategory.trim())
                    .last("limit 1"));
            if (category != null) {
                return category.getId();
            }
        }
        return DEFAULT_POLICY_CATEGORY_ID;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
