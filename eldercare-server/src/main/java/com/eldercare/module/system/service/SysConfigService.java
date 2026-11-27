package com.eldercare.module.system.service;

import com.eldercare.module.system.dto.ConfigItemDTO;
import com.eldercare.module.system.entity.SysConfig;

import java.util.List;
import java.util.Map;

/**
 * 系统参数服务。
 */
public interface SysConfigService {

    /**
     * 参数列表，按配置键排序。
     */
    List<SysConfig> list();

    /**
     * 批量新增或更新参数。
     */
    int batchSave(List<ConfigItemDTO> items);

    /**
     * 全量参数键值映射，key 为 config_key。
     */
    Map<String, String> allValues();
}
