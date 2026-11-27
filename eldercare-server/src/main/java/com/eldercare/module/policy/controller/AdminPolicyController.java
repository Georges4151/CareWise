package com.eldercare.module.policy.controller;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.policy.dto.CrawlTaskDTO;
import com.eldercare.module.policy.dto.DraftAdoptDTO;
import com.eldercare.module.policy.dto.DraftQuery;
import com.eldercare.module.policy.dto.PolicyAdminQuery;
import com.eldercare.module.policy.dto.PolicyAuditDTO;
import com.eldercare.module.policy.dto.PolicyItemDTO;
import com.eldercare.module.policy.entity.CrawlTask;
import com.eldercare.module.policy.entity.PolicyDraft;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.service.PolicyAdminService;
import com.eldercare.module.policy.vo.PolicySummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 政策管理（后台）接口，仅管理员可访问。
 */
@Tag(name = "政策管理")
@RestController
@RequestMapping("/api/admin/policy")
@RequiredArgsConstructor
public class AdminPolicyController {

    private final PolicyAdminService policyAdminService;

    /**
     * 全状态政策分页。
     */
    @Operation(summary = "政策分页（含草稿/待审核）")
    @GetMapping("/items")
    public Result<PageResult<PolicySummaryVO>> items(PolicyAdminQuery query) {
        requireAdmin();
        return Result.ok(policyAdminService.pageItems(query));
    }

    /**
     * 查询单个政策详情。
     */
    @Operation(summary = "政策详情")
    @GetMapping("/items/{id}")
    public Result<PolicyInfo> getItem(@PathVariable("id") Long id) {
        requireAdmin();
        return Result.ok(policyAdminService.getItem(id));
    }

    /**
     * 新增政策。
     */
    @Operation(summary = "新增政策")
    @PostMapping("/items")
    public Result<Long> createItem(@RequestBody @Valid PolicyItemDTO dto) {
        requireAdmin();
        return Result.ok(policyAdminService.createItem(dto));
    }

    /**
     * 编辑政策。
     */
    @Operation(summary = "编辑政策")
    @PutMapping("/items/{id}")
    public Result<Void> updateItem(@PathVariable("id") Long id,
                                   @RequestBody @Valid PolicyItemDTO dto) {
        requireAdmin();
        policyAdminService.updateItem(id, dto);
        return Result.ok();
    }

    /**
     * 审核政策。
     */
    @Operation(summary = "审核政策")
    @PutMapping("/items/{id}/audit")
    public Result<Void> audit(@PathVariable("id") Long id,
                              @RequestBody @Valid PolicyAuditDTO dto) {
        requireAdmin();
        policyAdminService.audit(id, dto);
        return Result.ok();
    }

    /**
     * 下架政策。
     */
    @Operation(summary = "下架政策")
    @PutMapping("/items/{id}/offline")
    public Result<Void> offline(@PathVariable("id") Long id) {
        requireAdmin();
        policyAdminService.offline(id);
        return Result.ok();
    }

    /**
     * 抓取任务列表。
     */
    @Operation(summary = "抓取任务列表")
    @GetMapping("/tasks")
    public Result<List<CrawlTask>> tasks() {
        requireAdmin();
        return Result.ok(policyAdminService.listTasks());
    }

    /**
     * 新增抓取任务。
     */
    @Operation(summary = "新增抓取任务")
    @PostMapping("/tasks")
    public Result<Long> createTask(@RequestBody @Valid CrawlTaskDTO dto) {
        requireAdmin();
        return Result.ok(policyAdminService.createTask(dto));
    }

    /**
     * 修改抓取任务。
     */
    @Operation(summary = "修改抓取任务")
    @PutMapping("/tasks/{id}")
    public Result<Void> updateTask(@PathVariable("id") Long id,
                                   @RequestBody @Valid CrawlTaskDTO dto) {
        requireAdmin();
        policyAdminService.updateTask(id, dto);
        return Result.ok();
    }

    /**
     * 删除抓取任务。
     */
    @Operation(summary = "删除抓取任务")
    @DeleteMapping("/tasks/{id}")
    public Result<Void> deleteTask(@PathVariable("id") Long id) {
        requireAdmin();
        policyAdminService.deleteTask(id);
        return Result.ok();
    }

    /**
     * 立即执行抓取任务。
     */
    @Operation(summary = "立即执行抓取任务")
    @PostMapping("/tasks/{id}/run")
    public Result<Map<String, Object>> runTask(@PathVariable("id") Long id) {
        requireAdmin();
        return Result.ok(policyAdminService.runTask(id));
    }

    /**
     * 抓取草稿分页。
     */
    @Operation(summary = "抓取草稿分页")
    @GetMapping("/drafts")
    public Result<PageResult<PolicyDraft>> drafts(DraftQuery query) {
        requireAdmin();
        return Result.ok(policyAdminService.pageDrafts(query));
    }

    /**
     * 采纳抓取草稿生成政策草稿。
     */
    @Operation(summary = "采纳抓取草稿")
    @PutMapping("/drafts/{id}/adopt")
    public Result<Long> adoptDraft(@PathVariable("id") Long id,
                                   @RequestBody(required = false) DraftAdoptDTO dto) {
        requireAdmin();
        return Result.ok(policyAdminService.adoptDraft(id, dto));
    }

    /**
     * 校验当前用户是否为管理员。
     */
    private void requireAdmin() {
        if (!SecurityUtil.isAdmin()) {
            throw new BizException(ResultCode.FORBIDDEN, "没有操作权限");
        }
    }
}
