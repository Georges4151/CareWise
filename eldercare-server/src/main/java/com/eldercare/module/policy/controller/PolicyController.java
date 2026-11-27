package com.eldercare.module.policy.controller;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.policy.dto.PolicyQuery;
import com.eldercare.module.policy.service.PolicyService;
import com.eldercare.module.policy.vo.PolicyCategoryTreeVO;
import com.eldercare.module.policy.vo.PolicyDetailVO;
import com.eldercare.module.policy.vo.PolicyFavoriteVO;
import com.eldercare.module.policy.vo.PolicyHistoryVO;
import com.eldercare.module.policy.vo.PolicySummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 政策资讯（老人端）接口。
 */
@Tag(name = "政策资讯")
@RestController
@RequestMapping("/api/policy")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    /**
     * 政策分类树。
     */
    @Operation(summary = "政策分类树")
    @GetMapping("/categories")
    public Result<List<PolicyCategoryTreeVO>> categories() {
        return Result.ok(policyService.listCategories());
    }

    /**
     * 政策条件分页。
     */
    @Operation(summary = "政策条件分页")
    @GetMapping("/list")
    public Result<PageResult<PolicySummaryVO>> list(PolicyQuery query) {
        return Result.ok(policyService.pagePolicies(query));
    }

    /**
     * 最新政策。
     */
    @Operation(summary = "最新政策")
    @GetMapping("/latest")
    public Result<List<PolicySummaryVO>> latest(@RequestParam(value = "limit", defaultValue = "5") int limit) {
        return Result.ok(policyService.listLatest(limit));
    }

    /**
     * 我的收藏。
     */
    @Operation(summary = "我的收藏")
    @GetMapping("/favorites")
    public Result<PageResult<PolicyFavoriteVO>> favorites(PageQuery query) {
        return Result.ok(policyService.pageFavorites(query));
    }

    /**
     * 我的浏览记录。
     */
    @Operation(summary = "我的浏览记录")
    @GetMapping("/history")
    public Result<PageResult<PolicyHistoryVO>> history(PageQuery query) {
        return Result.ok(policyService.pageHistory(query));
    }

    /**
     * 清空浏览记录。
     */
    @Operation(summary = "清空浏览记录")
    @DeleteMapping("/history")
    public Result<Void> clearHistory() {
        policyService.clearHistory();
        return Result.ok();
    }

    /**
     * 政策详情。
     */
    @Operation(summary = "政策详情")
    @GetMapping("/{id}")
    public Result<PolicyDetailVO> detail(@PathVariable("id") Long id) {
        return Result.ok(policyService.getPolicyDetail(id));
    }

    /**
     * 收藏政策。
     */
    @Operation(summary = "收藏政策")
    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable("id") Long id) {
        policyService.favorite(id);
        return Result.ok();
    }

    /**
     * 取消收藏。
     */
    @Operation(summary = "取消收藏")
    @DeleteMapping("/{id}/favorite")
    public Result<Void> unfavorite(@PathVariable("id") Long id) {
        policyService.unfavorite(id);
        return Result.ok();
    }
}
