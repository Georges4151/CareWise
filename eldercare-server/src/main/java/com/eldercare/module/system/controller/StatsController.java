package com.eldercare.module.system.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.system.service.StatsService;
import com.eldercare.module.system.support.AdminGuard;
import com.eldercare.module.system.vo.HotPolicyVO;
import com.eldercare.module.system.vo.HotQuestionVO;
import com.eldercare.module.system.vo.StatsOverviewVO;
import com.eldercare.module.system.vo.StatsTrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理端统计报表接口。
 */
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /**
     * 总览指标。
     */
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        AdminGuard.check();
        return Result.ok(statsService.overview());
    }

    /**
     * 问答量趋势。
     */
    @GetMapping("/trend")
    public Result<List<StatsTrendVO>> trend(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        AdminGuard.check();
        return Result.ok(statsService.trend(type, startDate, endDate));
    }

    /**
     * 热门问题。
     */
    @GetMapping("/hot-questions")
    public Result<List<HotQuestionVO>> hotQuestions(@RequestParam(required = false) Integer limit) {
        AdminGuard.check();
        return Result.ok(statsService.hotQuestions(limit));
    }

    /**
     * 热点政策。
     */
    @GetMapping("/hot-policies")
    public Result<List<HotPolicyVO>> hotPolicies(@RequestParam(required = false) Integer limit) {
        AdminGuard.check();
        return Result.ok(statsService.hotPolicies(limit));
    }
}
