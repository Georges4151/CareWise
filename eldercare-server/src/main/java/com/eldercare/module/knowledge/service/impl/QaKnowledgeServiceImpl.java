package com.eldercare.module.knowledge.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.ai.vector.VectorIndexService;
import com.eldercare.module.knowledge.dto.KnowledgeAuditDTO;
import com.eldercare.module.knowledge.dto.KnowledgeItemDTO;
import com.eldercare.module.knowledge.entity.KnowledgeCategory;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.knowledge.service.QaKnowledgeService;
import com.eldercare.module.knowledge.vo.KnowledgeImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识条目服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QaKnowledgeServiceImpl implements QaKnowledgeService {

    private static final int DEFAULT_AUDIT_STATUS = 0;
    private static final int DEFAULT_STATUS = 1;
    private static final int SOURCE_MANUAL = 1;
    private static final int VEC_STATUS_NOT_READY = 0;
    private static final int MAX_ERROR_ROWS = 10;
    private static final String EXPORT_FILE_NAME = "知识库导出.xlsx";
    private static final String EXCEL_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final KnowledgeCategoryMapper knowledgeCategoryMapper;
    private final VectorIndexService vectorIndexService;

    @Override
    public PageResult<QaKnowledge> page(long page, long size, Long categoryId, String keyword,
                                        Integer auditStatus, Integer status) {
        Page<QaKnowledge> result = qaKnowledgeMapper.selectPage(new Page<>(page, size),
                buildQuery(categoryId, keyword, auditStatus, status));
        return PageResult.of(result);
    }

    @Override
    public Long create(KnowledgeItemDTO dto) {
        if (dto.getCategoryId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择知识分类");
        }
        if (!StringUtils.hasText(dto.getQuestion())) {
            throw new BizException(ResultCode.PARAM_ERROR, "标准问题不能为空");
        }
        if (knowledgeCategoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "分类不存在");
        }

        QaKnowledge entity = new QaKnowledge();
        entity.setCategoryId(dto.getCategoryId());
        entity.setQuestion(dto.getQuestion().trim());
        entity.setSimilarQuestions(dto.getSimilarQuestions());
        entity.setAnswer(dto.getAnswer());
        entity.setKeywords(dto.getKeywords());
        entity.setRefPolicyId(dto.getRefPolicyId());
        entity.setSourceType(SOURCE_MANUAL);
        entity.setAuditStatus(DEFAULT_AUDIT_STATUS);
        entity.setStatus(DEFAULT_STATUS);
        entity.setHitCount(0);
        entity.setVecStatus(VEC_STATUS_NOT_READY);
        qaKnowledgeMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void update(Long id, KnowledgeItemDTO dto) {
        QaKnowledge exist = qaKnowledgeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "知识条目不存在");
        }

        QaKnowledge update = new QaKnowledge();
        update.setId(id);
        if (dto.getCategoryId() != null) {
            if (knowledgeCategoryMapper.selectById(dto.getCategoryId()) == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "分类不存在");
            }
            update.setCategoryId(dto.getCategoryId());
        }
        if (StringUtils.hasText(dto.getQuestion())) {
            update.setQuestion(dto.getQuestion().trim());
        }
        if (dto.getSimilarQuestions() != null) {
            update.setSimilarQuestions(dto.getSimilarQuestions());
        }
        if (dto.getAnswer() != null) {
            update.setAnswer(dto.getAnswer());
        }
        if (dto.getKeywords() != null) {
            update.setKeywords(dto.getKeywords());
        }
        if (dto.getRefPolicyId() != null) {
            update.setRefPolicyId(dto.getRefPolicyId());
        }
        if (dto.getStatus() != null) {
            update.setStatus(dto.getStatus());
        }
        qaKnowledgeMapper.updateById(update);

        QaKnowledge latest = qaKnowledgeMapper.selectById(id);
        if (latest != null && Integer.valueOf(1).equals(latest.getStatus())
                && Integer.valueOf(1).equals(latest.getAuditStatus())) {
            vectorIndexService.indexOne(id);
        } else {
            vectorIndexService.removeOne(id);
        }
    }

    @Override
    public void delete(Long id) {
        QaKnowledge exist = qaKnowledgeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "知识条目不存在");
        }
        vectorIndexService.removeOne(id);
        qaKnowledgeMapper.deleteById(id);
    }

    @Override
    public void audit(Long id, KnowledgeAuditDTO dto) {
        if (dto == null || dto.getPass() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "审核结果不能为空");
        }
        QaKnowledge exist = qaKnowledgeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "知识条目不存在");
        }

        QaKnowledge update = new QaKnowledge();
        update.setId(id);
        if (Boolean.TRUE.equals(dto.getPass())) {
            update.setAuditStatus(1);
            update.setStatus(1);
        } else {
            update.setAuditStatus(2);
            update.setStatus(0);
            log.info("知识条目 {} 审核驳回，原因：{}", id, dto.getReason());
        }
        qaKnowledgeMapper.updateById(update);
        if (Boolean.TRUE.equals(dto.getPass())) {
            vectorIndexService.indexOne(id);
        } else {
            vectorIndexService.removeOne(id);
        }
    }

    @Override
    public KnowledgeImportResultVO importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "Excel 格式不正确");
        }

        List<Map<Integer, String>> rows;
        try (InputStream inputStream = file.getInputStream()) {
            rows = EasyExcel.read(inputStream).sheet().headRowNumber(1).doReadSync();
        } catch (Exception e) {
            log.warn("知识库导入解析失败：{}", e.getMessage());
            throw new BizException(ResultCode.PARAM_ERROR, "Excel 格式不正确");
        }
        if (rows == null || rows.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "Excel 格式不正确");
        }

        Map<String, Long> categoryCache = new HashMap<>();
        List<String> errors = new ArrayList<>();
        int success = 0;
        for (int i = 0; i < rows.size(); i++) {
            int rowNo = i + 2;
            Map<Integer, String> row = rows.get(i);
            if (row == null) {
                errors.add("第" + rowNo + "行：数据为空");
                continue;
            }
            String categoryName = trimToNull(row.get(0));
            String question = trimToNull(row.get(1));
            if (categoryName == null) {
                errors.add("第" + rowNo + "行：分类名称为空");
                continue;
            }
            if (question == null) {
                errors.add("第" + rowNo + "行：标准问题为空");
                continue;
            }

            try {
                Long categoryId = resolveCategoryId(categoryName, categoryCache);
                QaKnowledge entity = new QaKnowledge();
                entity.setCategoryId(categoryId);
                entity.setQuestion(cut(question, 255));
                entity.setSimilarQuestions(cut(trimToNull(row.get(2)), 1000));
                entity.setAnswer(trimToNull(row.get(3)));
                entity.setKeywords(cut(trimToNull(row.get(4)), 255));
                entity.setSourceType(SOURCE_MANUAL);
                entity.setAuditStatus(DEFAULT_AUDIT_STATUS);
                entity.setStatus(DEFAULT_STATUS);
                entity.setHitCount(0);
                entity.setVecStatus(VEC_STATUS_NOT_READY);
                qaKnowledgeMapper.insert(entity);
                success++;
            } catch (Exception e) {
                log.warn("知识库导入第{}行失败：{}", rowNo, e.getMessage());
                errors.add("第" + rowNo + "行：写入失败");
            }
        }

        int total = rows.size();
        KnowledgeImportResultVO result = new KnowledgeImportResultVO();
        result.setTotal(total);
        result.setSuccess(success);
        result.setFail(total - success);
        result.setErrors(errors.size() > MAX_ERROR_ROWS
                ? new ArrayList<>(errors.subList(0, MAX_ERROR_ROWS)) : errors);
        return result;
    }

    @Override
    public void export(Long categoryId, String keyword, HttpServletResponse response) {
        List<QaKnowledge> list = qaKnowledgeMapper.selectList(
                buildQuery(categoryId, keyword, null, null));

        Map<Long, String> categoryNames = knowledgeCategoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(KnowledgeCategory::getId, KnowledgeCategory::getName, (a, b) -> a));

        List<List<String>> head = new ArrayList<>();
        head.add(List.of("分类名称"));
        head.add(List.of("标准问题"));
        head.add(List.of("相似问法"));
        head.add(List.of("标准答案"));
        head.add(List.of("关键词"));
        head.add(List.of("命中次数"));
        head.add(List.of("审核状态"));
        head.add(List.of("状态"));

        List<List<String>> data = new ArrayList<>();
        for (QaKnowledge knowledge : list) {
            List<String> row = new ArrayList<>();
            row.add(categoryNames.getOrDefault(knowledge.getCategoryId(), ""));
            row.add(nullToEmpty(knowledge.getQuestion()));
            row.add(nullToEmpty(knowledge.getSimilarQuestions()));
            row.add(nullToEmpty(knowledge.getAnswer()));
            row.add(nullToEmpty(knowledge.getKeywords()));
            row.add(String.valueOf(knowledge.getHitCount() == null ? 0 : knowledge.getHitCount()));
            row.add(auditStatusText(knowledge.getAuditStatus()));
            row.add(statusText(knowledge.getStatus()));
            data.add(row);
        }

        try {
            response.setContentType(EXCEL_CONTENT_TYPE);
            response.setCharacterEncoding("UTF-8");
            String fileName = URLEncoder.encode(EXPORT_FILE_NAME, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            response.setHeader("Content-Disposition",
                    "attachment;filename=" + fileName + ";filename*=UTF-8''" + fileName);
            EasyExcel.write(response.getOutputStream()).head(head).sheet("知识库").doWrite(data);
            response.flushBuffer();
        } catch (IOException e) {
            log.error("知识库导出失败", e);
            throw new BizException(ResultCode.SYSTEM_ERROR, "导出失败");
        }
    }

    @Override
    public Map<String, Object> rebuildIndex() {
        return vectorIndexService.rebuildAll();
    }

    private LambdaQueryWrapper<QaKnowledge> buildQuery(Long categoryId, String keyword,
                                                       Integer auditStatus, Integer status) {
        LambdaQueryWrapper<QaKnowledge> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            wrapper.eq(QaKnowledge::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(QaKnowledge::getQuestion, kw)
                    .or().like(QaKnowledge::getKeywords, kw)
                    .or().like(QaKnowledge::getSimilarQuestions, kw));
        }
        if (auditStatus != null) {
            wrapper.eq(QaKnowledge::getAuditStatus, auditStatus);
        }
        if (status != null) {
            wrapper.eq(QaKnowledge::getStatus, status);
        }
        wrapper.orderByDesc(QaKnowledge::getCreateTime).orderByDesc(QaKnowledge::getId);
        return wrapper;
    }

    /**
     * 按名称查找分类，不存在时自动创建顶级分类。
     */
    private Long resolveCategoryId(String categoryName, Map<String, Long> categoryCache) {
        Long cached = categoryCache.get(categoryName);
        if (cached != null) {
            return cached;
        }
        KnowledgeCategory category = knowledgeCategoryMapper.selectOne(
                new LambdaQueryWrapper<KnowledgeCategory>()
                        .eq(KnowledgeCategory::getName, categoryName)
                        .last("limit 1"));
        if (category == null) {
            category = new KnowledgeCategory();
            category.setParentId(0L);
            category.setName(cut(categoryName, 50));
            category.setSort(0);
            category.setStatus(1);
            knowledgeCategoryMapper.insert(category);
        }
        categoryCache.put(categoryName, category.getId());
        return category.getId();
    }

    private String auditStatusText(Integer auditStatus) {
        if (auditStatus == null) {
            return "待审核";
        }
        return switch (auditStatus) {
            case 1 -> "已通过";
            case 2 -> "已驳回";
            default -> "待审核";
        };
    }

    private String statusText(Integer status) {
        return status != null && status == 1 ? "启用" : "禁用";
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String cut(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
