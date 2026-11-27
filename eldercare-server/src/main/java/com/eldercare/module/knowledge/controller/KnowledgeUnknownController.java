package com.eldercare.module.knowledge.controller;

import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.knowledge.dto.UnknownToKnowledgeDTO;
import com.eldercare.module.knowledge.entity.QaUnknown;
import com.eldercare.module.knowledge.service.QaUnknownService;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.support.AdminGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端未命中问题接口。
 */
@RestController
@RequestMapping("/api/admin/knowledge/unknown")
@RequiredArgsConstructor
public class KnowledgeUnknownController {

    private final QaUnknownService qaUnknownService;

    /**
     * 未命中问题分页。
     */
    @GetMapping
    public Result<PageResult<QaUnknown>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword) {
        AdminGuard.check();
        return Result.ok(qaUnknownService.page(page, size, keyword));
    }

    /**
     * 未命中问题转知识条目。
     */
    @PostMapping("/{id}/to-knowledge")
    @OpLog(module = "知识库", action = "未命中转知识")
    public Result<Long> toKnowledge(@PathVariable Long id, @RequestBody @Valid UnknownToKnowledgeDTO dto) {
        AdminGuard.check();
        return Result.ok(qaUnknownService.toKnowledge(id, dto));
    }
}
