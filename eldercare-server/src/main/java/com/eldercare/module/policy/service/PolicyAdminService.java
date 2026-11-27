package com.eldercare.module.policy.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.policy.dto.CrawlTaskDTO;
import com.eldercare.module.policy.dto.DraftAdoptDTO;
import com.eldercare.module.policy.dto.DraftQuery;
import com.eldercare.module.policy.dto.PolicyAdminQuery;
import com.eldercare.module.policy.dto.PolicyAuditDTO;
import com.eldercare.module.policy.dto.PolicyItemDTO;
import com.eldercare.module.policy.entity.CrawlTask;
import com.eldercare.module.policy.entity.PolicyDraft;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.vo.PolicySummaryVO;

import java.util.List;
import java.util.Map;

/**
 * 政策管理（后台）服务。
 */
public interface PolicyAdminService {

    /**
     * 全状态政策分页。
     */
    PageResult<PolicySummaryVO> pageItems(PolicyAdminQuery query);

    /**
     * 查询单个政策详情，供后台编辑草稿回填。
     */
    PolicyInfo getItem(Long id);

    /**
     * 新增政策，默认草稿状态、人工录入来源。
     */
    Long createItem(PolicyItemDTO dto);

    /**
     * 编辑政策，仅草稿 / 待审核 / 已下架可编辑。
     */
    void updateItem(Long id, PolicyItemDTO dto);

    /**
     * 审核政策，通过后自动生成知识条目。
     */
    void audit(Long id, PolicyAuditDTO dto);

    /**
     * 下架政策。
     */
    void offline(Long id);

    /**
     * 抓取任务列表。
     */
    List<CrawlTask> listTasks();

    /**
     * 新增抓取任务。
     */
    Long createTask(CrawlTaskDTO dto);

    /**
     * 修改抓取任务。
     */
    void updateTask(Long id, CrawlTaskDTO dto);

    /**
     * 删除抓取任务。
     */
    void deleteTask(Long id);

    /**
     * 立即执行一次抓取任务，成功写入草稿并记录日志。
     */
    Map<String, Object> runTask(Long id);

    /**
     * 抓取草稿分页。
     */
    PageResult<PolicyDraft> pageDrafts(DraftQuery query);

    /**
     * 采纳抓取草稿生成政策草稿，返回政策ID。
     */
    Long adoptDraft(Long id, DraftAdoptDTO dto);
}
