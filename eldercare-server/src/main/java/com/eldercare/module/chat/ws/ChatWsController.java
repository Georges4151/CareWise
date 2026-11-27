package com.eldercare.module.chat.ws;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.eldercare.module.chat.dto.WsChatReadDTO;
import com.eldercare.module.chat.dto.WsChatSendDTO;
import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import com.eldercare.module.chat.support.HumanChatSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.security.Principal;

/**
 * WebSocket 消息收发。
 * <p>目的地 /app/chat.send、/app/chat.read；消息通过 /topic 主题下发给老人端与客服端。</p>
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatWsController {

    private static final int SENDER_USER = 1;
    private static final int SENDER_AGENT = 3;

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final HumanChatSender humanChatSender;

    /**
     * 收发会话消息。
     */
    @MessageMapping("/chat.send")
    public void send(@Payload WsChatSendDTO dto, Principal principal) {
        if (dto == null) {
            return;
        }
        humanChatSender.send(parseUserId(principal), dto.getSessionId(), dto.getContent(), dto.getType());
    }

    /**
     * 已读回执：把会话中对方发来的消息置为已读。
     */
    @MessageMapping("/chat.read")
    public void read(@Payload WsChatReadDTO dto, Principal principal) {
        Long userId = parseUserId(principal);
        if (userId == null || dto == null || dto.getSessionId() == null) {
            return;
        }
        ChatSession session = chatSessionMapper.selectById(dto.getSessionId());
        if (session == null) {
            return;
        }
        int senderType;
        if (userId.equals(session.getUserId())) {
            senderType = SENDER_USER;
        } else if (session.getAgentId() != null && userId.equals(session.getAgentId())) {
            senderType = SENDER_AGENT;
        } else {
            return;
        }
        chatMessageMapper.update(null, new UpdateWrapper<ChatMessage>()
                .set("read_flag", 1)
                .eq("session_id", dto.getSessionId())
                .ne("sender_type", senderType));
    }

    private Long parseUserId(Principal principal) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            return null;
        }
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
