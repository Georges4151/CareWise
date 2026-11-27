package com.eldercare.module.system.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.dto.ConfigItemDTO;
import com.eldercare.module.system.entity.SysConfig;
import com.eldercare.module.system.service.SysConfigService;
import com.eldercare.module.system.support.AdminGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端系统参数接口。
 */
@RestController
@RequestMapping("/api/admin/configs")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    /**
     * 参数列表。
     */
    @GetMapping
    public Result<List<SysConfig>> list() {
        AdminGuard.check();
        return Result.ok(sysConfigService.list());
    }

    /**
     * 批量新增或更新参数。
     */
    @PutMapping
    @OpLog(module = "系统参数", action = "修改参数")
    public Result<Integer> batchSave(@RequestBody List<ConfigItemDTO> items) {
        AdminGuard.check();
        return Result.ok(sysConfigService.batchSave(items));
    }
}
