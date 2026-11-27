package com.eldercare.module.agent.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.module.agent.entity.CsAgentStatus;
import com.eldercare.module.agent.mapper.CsAgentStatusMapper;
import com.eldercare.module.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 客服心跳超时监控任务。
 * <p>客服工作台按 agent.heartbeat_seconds 秒周期上报心跳，超过 3 个周期未上报即判定掉线，
 * 定时将坐席状态置为离线，并从 Redis 在线集合中移除。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentHeartbeatMonitor {

    /** 心跳间隔配置键 */
    private static final String HEARTBEAT_KEY = "agent.heartbeat_seconds";

    /** 默认心跳间隔（秒） */
    private static final int DEFAULT_HEARTBEAT_SECONDS = 30;

    /** 允许丢失的心跳周期倍数 */
    private static final int HEARTBEAT_LOST_MULTIPLE = 3;

    /** 离线状态值 */
    private static final int STATUS_OFFLINE = 0;

    private final CsAgentStatusMapper csAgentStatusMapper;
    private final SysConfigService sysConfigService;
    private final RedisUtil redisUtil;

    /**
     * 扫描心跳超时的客服并置为离线。
     */
    @Scheduled(fixedDelay = 30000L, initialDelay = 60000L)
    public void offlineTimeoutAgents() {
        int heartbeatSeconds = resolveHeartbeatSeconds();
        LocalDateTime deadline = LocalDateTime.now().minusSeconds(heartbeatSeconds * (long) HEARTBEAT_LOST_MULTIPLE);

        LambdaQueryWrapper<CsAgentStatus> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(CsAgentStatus::getOnlineStatus, STATUS_OFFLINE)
                .isNotNull(CsAgentStatus::getLastHeartbeat)
                .lt(CsAgentStatus::getLastHeartbeat, deadline);
        List<CsAgentStatus> timeoutAgents = csAgentStatusMapper.selectList(wrapper);
        if (timeoutAgents.isEmpty()) {
            return;
        }

        for (CsAgentStatus agent : timeoutAgents) {
            LambdaUpdateWrapper<CsAgentStatus> update = new LambdaUpdateWrapper<>();
            update.eq(CsAgentStatus::getId, agent.getId())
                    .set(CsAgentStatus::getOnlineStatus, STATUS_OFFLINE);
            csAgentStatusMapper.update(null, update);
            redisUtil.stateSetRemove(RedisKeys.agentOnline(), String.valueOf(agent.getAgentId()));
            log.info("客服 {} 心跳超时（最后心跳 {}），已置为离线", agent.getAgentId(), agent.getLastHeartbeat());
        }
    }

    /**
     * 读取心跳间隔配置，配置缺失、解析异常或非正数时回退默认值。
     */
    private int resolveHeartbeatSeconds() {
        try {
            Map<String, String> config = sysConfigService.allValues();
            String value = config == null ? null : config.get(HEARTBEAT_KEY);
            if (value == null) {
                return DEFAULT_HEARTBEAT_SECONDS;
            }
            int seconds = Integer.parseInt(value.trim());
            return seconds > 0 ? seconds : DEFAULT_HEARTBEAT_SECONDS;
        } catch (Exception e) {
            log.warn("读取心跳配置 {} 失败，回退默认 {} 秒：{}", HEARTBEAT_KEY, DEFAULT_HEARTBEAT_SECONDS, e.getMessage());
            return DEFAULT_HEARTBEAT_SECONDS;
        }
    }
}
