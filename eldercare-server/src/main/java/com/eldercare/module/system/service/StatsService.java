package com.eldercare.module.system.service;

import com.eldercare.module.system.vo.HotPolicyVO;
import com.eldercare.module.system.vo.HotQuestionVO;
import com.eldercare.module.system.vo.StatsOverviewVO;
import com.eldercare.module.system.vo.StatsTrendVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 统计报表服务。
 */
public interface StatsService {

    /**
     * 总览指标。
     */
    StatsOverviewVO overview();

    /**
     * 问答量趋势。
     */
    List<StatsTrendVO> trend(String type, LocalDate startDate, LocalDate endDate);

    /**
     * 热门问题 TopN。
     */
    List<HotQuestionVO> hotQuestions(Integer limit);

    /**
     * 热点政策 TopN。
     */
    List<HotPolicyVO> hotPolicies(Integer limit);
}
