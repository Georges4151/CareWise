package com.eldercare.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.system.dto.ConfigItemDTO;
import com.eldercare.module.system.entity.SysConfig;
import com.eldercare.module.system.mapper.SysConfigMapper;
import com.eldercare.module.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统参数服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigServiceImpl implements SysConfigService {

    private static final String DEFAULT_VALUE_TYPE = "string";
    private static final String DEFAULT_REMARK = "系统参数";

    private final SysConfigMapper sysConfigMapper;

    @Override
    public List<SysConfig> list() {
        return sysConfigMapper.selectList(new LambdaQueryWrapper<SysConfig>()
                .orderByAsc(SysConfig::getConfigKey));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchSave(List<ConfigItemDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "参数列表不能为空");
        }

        int count = 0;
        for (ConfigItemDTO item : items) {
            if (item == null || !StringUtils.hasText(item.getConfigKey())) {
                continue;
            }
            String configKey = item.getConfigKey().trim();
            SysConfig exist = sysConfigMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, configKey)
                    .last("limit 1"));
            if (exist == null) {
                SysConfig config = new SysConfig();
                config.setConfigKey(configKey);
                config.setConfigValue(item.getConfigValue());
                config.setValueType(DEFAULT_VALUE_TYPE);
                config.setRemark(DEFAULT_REMARK);
                sysConfigMapper.insert(config);
            } else {
                SysConfig update = new SysConfig();
                update.setId(exist.getId());
                update.setConfigValue(item.getConfigValue());
                sysConfigMapper.updateById(update);
            }
            count++;
        }
        log.info("系统参数批量保存完成，共 {} 项", count);
        return count;
    }

    @Override
    public Map<String, String> allValues() {
        Map<String, String> values = new LinkedHashMap<>();
        for (SysConfig config : sysConfigMapper.selectList(null)) {
            if (config != null && StringUtils.hasText(config.getConfigKey())) {
                values.put(config.getConfigKey(), config.getConfigValue());
            }
        }
        return values;
    }
}
