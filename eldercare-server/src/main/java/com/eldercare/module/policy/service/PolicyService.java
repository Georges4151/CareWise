package com.eldercare.module.policy.service;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.module.policy.dto.PolicyQuery;
import com.eldercare.module.policy.vo.PolicyCategoryTreeVO;
import com.eldercare.module.policy.vo.PolicyDetailVO;
import com.eldercare.module.policy.vo.PolicyFavoriteVO;
import com.eldercare.module.policy.vo.PolicyHistoryVO;
import com.eldercare.module.policy.vo.PolicySummaryVO;

import java.util.List;

/**
 * 政策资讯（老人端）服务。
 */
public interface PolicyService {

    /**
     * 政策分类树。
     */
    List<PolicyCategoryTreeVO> listCategories();

    /**
     * 已发布政策条件分页。
     */
    PageResult<PolicySummaryVO> pagePolicies(PolicyQuery query);

    /**
     * 政策详情，同时累加浏览量并记录浏览行为。
     */
    PolicyDetailVO getPolicyDetail(Long id);

    /**
     * 最新已发布政策。
     */
    List<PolicySummaryVO> listLatest(int limit);

    /**
     * 收藏政策（重复收藏幂等）。
     */
    void favorite(Long policyId);

    /**
     * 取消收藏（未收藏时幂等）。
     */
    void unfavorite(Long policyId);

    /**
     * 我的收藏分页。
     */
    PageResult<PolicyFavoriteVO> pageFavorites(PageQuery query);

    /**
     * 我的浏览记录分页，同一政策只保留最近一次。
     */
    PageResult<PolicyHistoryVO> pageHistory(PageQuery query);

    /**
     * 清空我的浏览记录。
     */
    void clearHistory();
}
