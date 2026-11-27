package com.eldercare.module.system.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 管理后台总览指标。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 今日问答量 */
    private Long todayQa;

    /** 今日 AI 回答量 */
    private Long todayAi;

    /** 今日人工接待量 */
    private Long todayHuman;

    /** 今日转人工次数 */
    private Long todayTransfer;

    /** 今日知识命中率（百分比） */
    private BigDecimal hitRate;

    /** 今日平均评分 */
    private BigDecimal avgRating;

    /** 用户总数 */
    private Long userTotal;

    /** 老人用户数 */
    private Long elderlyTotal;

    /** 客服数 */
    private Long agentTotal;

    /** 已发布政策数 */
    private Long policyTotal;

    /** 已审核启用的知识条目数 */
    private Long knowledgeTotal;

    /** 排队中会话数 */
    private Long waitingCount;

    /** 人工进行中会话数 */
    private Long servingCount;
}
