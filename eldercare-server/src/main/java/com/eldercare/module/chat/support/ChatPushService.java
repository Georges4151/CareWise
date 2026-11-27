package com.eldercare.module.chat.support;

import com.eldercare.module.chat.entity.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * WebSocket 推送封装：统一用户、客服与广播的目的地。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatPushService {

    private static final String USER_DESTINATION = "/topic/user/%s/reply";
    private static final String AGENT_DESTINATION = "/topic/agent/%s/message";
    private static final String NEW_SESSION_DESTINATION = "/topic/agent/new-session";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 推送消息给老人端。
     */
    public void pushToUser(Long userId, Object payload) {
        if (userId == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend(String.format(USER_DESTINATION, userId), payload);
        } catch (Exception e) {
            log.warn("推送用户消息失败，userId={}，原因={}", userId, e.getMessage());
        }
    }

    /**
     * 推送消息给客服端。
     */
    public void pushToAgent(Long agentId, Object payload) {
        if (agentId == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend(String.format(AGENT_DESTINATION, agentId), payload);
        } catch (Exception e) {
            log.warn("推送客服消息失败，agentId={}，原因={}", agentId, e.getMessage());
        }
    }

    /**
     * 广播新会话提醒给所有在线客服。
     */
    public void broadcastNewSession(Object payload) {
        try {
            messagingTemplate.convertAndSend(NEW_SESSION_DESTINATION, payload);
        } catch (Exception e) {
            log.warn("广播新会话失败，原因={}", e.getMessage());
        }
    }

    /**
     * 消息实体转 WebSocket 传输结构，时间统一格式化为字符串。
     */
    public Map<String, Object> toPayload(ChatMessage message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", message.getId());
        payload.put("sessionId", message.getSessionId());
        payload.put("senderType", message.getSenderType());
        payload.put("senderId", message.getSenderId());
        payload.put("contentType", message.getContentType());
        payload.put("content", message.getContent());
        payload.put("createTime", message.getCreateTime() == null
                ? null : message.getCreateTime().format(TIME_FORMATTER));
        return payload;
    }
}
