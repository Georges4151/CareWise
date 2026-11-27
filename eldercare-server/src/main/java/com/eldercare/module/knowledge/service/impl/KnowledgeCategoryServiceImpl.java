package com.eldercare.module.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.knowledge.dto.KnowledgeCategoryDTO;
import com.eldercare.module.knowledge.entity.KnowledgeCategory;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.knowledge.service.KnowledgeCategoryService;
import com.eldercare.module.knowledge.vo.KnowledgeCategoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识分类服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeCategoryServiceImpl implements KnowledgeCategoryService {

    private static final long ROOT_PARENT_ID = 0L;
    private static final int MAX_DEPTH = 50;

    private final KnowledgeCategoryMapper knowledgeCategoryMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;

    @Override
    public List<KnowledgeCategoryVO> tree() {
        List<KnowledgeCategory> list = knowledgeCategoryMapper.selectList(new LambdaQueryWrapper<KnowledgeCategory>()
                .orderByAsc(KnowledgeCategory::getSort)
                .orderByAsc(KnowledgeCategory::getId));

        Map<Long, KnowledgeCategoryVO> voMap = new LinkedHashMap<>();
        for (KnowledgeCategory category : list) {
            voMap.put(category.getId(), toVO(category));
        }

        List<KnowledgeCategoryVO> roots = new ArrayList<>();
        for (KnowledgeCategoryVO vo : voMap.values()) {
            Long parentId = vo.getParentId();
            KnowledgeCategoryVO parent = parentId == null ? null : voMap.get(parentId);
            if (parentId == null || parentId == ROOT_PARENT_ID || parent == null) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    @Override
    public Long create(KnowledgeCategoryDTO dto) {
        long parentId = dto.getParentId() == null ? ROOT_PARENT_ID : dto.getParentId();
        checkParentExists(parentId);

        KnowledgeCategory category = new KnowledgeCategory();
        category.setParentId(parentId);
        category.setName(dto.getName().trim());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        knowledgeCategoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void update(Long id, KnowledgeCategoryDTO dto) {
        KnowledgeCategory exist = knowledgeCategoryMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "分类不存在");
        }

        long parentId = dto.getParentId() == null ? defaultLong(exist.getParentId()) : dto.getParentId();
        if (parentId == id) {
            throw new BizException(ResultCode.PARAM_ERROR, "父分类不能是自己");
        }
        checkParentExists(parentId);
        checkCycle(id, parentId);

        KnowledgeCategory update = new KnowledgeCategory();
        update.setId(id);
        update.setParentId(parentId);
        if (StringUtils.hasText(dto.getName())) {
            update.setName(dto.getName().trim());
        }
        if (dto.getSort() != null) {
            update.setSort(dto.getSort());
        }
        if (dto.getStatus() != null) {
            update.setStatus(dto.getStatus());
        }
        knowledgeCategoryMapper.updateById(update);
    }

    @Override
    public void delete(Long id) {
        KnowledgeCategory exist = knowledgeCategoryMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "分类不存在");
        }

        Long childCount = knowledgeCategoryMapper.selectCount(new LambdaQueryWrapper<KnowledgeCategory>()
                .eq(KnowledgeCategory::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BizException(ResultCode.BIZ_ERROR, "该分类下还有数据");
        }

        Long itemCount = qaKnowledgeMapper.selectCount(new LambdaQueryWrapper<QaKnowledge>()
                .eq(QaKnowledge::getCategoryId, id));
        if (itemCount != null && itemCount > 0) {
            throw new BizException(ResultCode.BIZ_ERROR, "该分类下还有数据");
        }

        knowledgeCategoryMapper.deleteById(id);
    }

    private void checkParentExists(long parentId) {
        if (parentId != ROOT_PARENT_ID && knowledgeCategoryMapper.selectById(parentId) == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "父分类不存在");
        }
    }

    /**
     * 防止把分类挂到自己的子孙节点下形成环。
     */
    private void checkCycle(Long id, long parentId) {
        long cursor = parentId;
        int depth = 0;
        while (cursor != ROOT_PARENT_ID && depth < MAX_DEPTH) {
            if (cursor == id) {
                throw new BizException(ResultCode.PARAM_ERROR, "父分类不能是当前分类或其子分类");
            }
            KnowledgeCategory parent = knowledgeCategoryMapper.selectById(cursor);
            if (parent == null) {
                break;
            }
            cursor = defaultLong(parent.getParentId());
            depth++;
        }
    }

    private KnowledgeCategoryVO toVO(KnowledgeCategory category) {
        KnowledgeCategoryVO vo = new KnowledgeCategoryVO();
        vo.setId(category.getId());
        vo.setParentId(category.getParentId());
        vo.setName(category.getName());
        vo.setSort(category.getSort());
        vo.setStatus(category.getStatus());
        return vo;
    }

    private long defaultLong(Long value) {
        return value == null ? 0L : value;
    }
}
