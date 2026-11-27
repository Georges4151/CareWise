package com.eldercare.module.chat.support;

import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 人工会话消息发送，供 WebSocket 与 HTTP 两条通道共用。
 * <p>仅会话所属老人和当前接待客服可以发送消息，发送后按会话状态推送给双方。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HumanChatSender {

    private static final int SENDER_USER = 1;
    private static final int SENDER_AGENT = 3;
    private static final int SENDER_SYSTEM = 4;
    private static final int CONTENT_TEXT = 1;
    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final int SESSION_STATUS_QUEUE = 0;
    private static final int SESSION_STATUS_HUMAN = 2;

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatPushService chatPushService;

    /**
     * 发送一条会话消息。
     *
     * @return 保存后用于推送的消息结构；会话不存在或发送人无权时返回 null
     */
    public Map<String, Object> send(Long userId, Long sessionId, String content, Integer type) {
        if (userId == null || sessionId == null || !StringUtils.hasText(content)) {
            return null;
        }
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null) {
            return null;
        }

        Integer senderType;
        Long senderId;
        if (userId.equals(session.getUserId())) {
            senderType = SENDER_USER;
            senderId = userId;
        } else if (session.getAgentId() != null && userId.equals(session.getAgentId())
                && Integer.valueOf(SESSION_STATUS_HUMAN).equals(session.getStatus())) {
            senderType = SENDER_AGENT;
            senderId = userId;
        } else {
            log.warn("非法会话消息发送，userId={}，sessionId={}", userId, sessionId);
            return null;
        }

        String text = content.trim();
        if (text.length() > MAX_CONTENT_LENGTH) {
            text = text.substring(0, MAX_CONTENT_LENGTH);
        }

        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setSenderType(senderType);
        message.setSenderId(senderId);
        message.setContentType(type == null ? CONTENT_TEXT : type);
        message.setContent(text);
        message.setReadFlag(0);
        chatMessageMapper.insert(message);

        Map<String, Object> payload = chatPushService.toPayload(message);
        if (session.getAgentId() != null) {
            chatPushService.pushToUser(session.getUserId(), payload);
            chatPushService.pushToAgent(session.getAgentId(), payload);
        } else if (Integer.valueOf(SESSION_STATUS_QUEUE).equals(session.getStatus())) {
            chatPushService.pushToUser(session.getUserId(), waitingNotice(session.getId()));
        } else {
            chatPushService.pushToUser(session.getUserId(), payload);
        }
        return payload;
    }

    private Map<String, Object> waitingNotice(Long sessionId) {
        Map<String, Object> notice = new LinkedHashMap<>();
        notice.put("sessionId", sessionId);
        notice.put("senderType", SENDER_SYSTEM);
        notice.put("content", "已收到您的消息，客服接入后会第一时间回复，请稍候。");
        return notice;
    }
}
