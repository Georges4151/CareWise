package com.eldercare.module.chat.ws;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;

/**
 * STOMP 通道拦截器：CONNECT 时把握手阶段校验出的 userId 设为 Principal。
 * <p>Principal 名称即 userId 字符串，@MessageMapping 可通过 Principal 获取。</p>
 */
@Slf4j
@Component
public class ChatStompAuthInterceptor implements ChannelInterceptor {

    private static final String ATTR_USER_ID = "userId";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            Map<String, Object> attributes = accessor.getSessionAttributes();
            if (attributes == null || attributes.get(ATTR_USER_ID) == null) {
                log.warn("STOMP CONNECT 缺少握手用户信息，拒绝认证");
                return message;
            }
            String userId = String.valueOf(attributes.get(ATTR_USER_ID));
            accessor.setUser(new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
        }
        return message;
    }
}
