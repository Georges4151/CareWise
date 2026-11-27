package com.eldercare.module.chat.ws;

import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.util.JwtUtil;
import com.eldercare.common.util.RedisUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手鉴权：读取 query 参数 token，校验 JWT 与 Redis 登录态。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    private static final String ATTR_USER_ID = "userId";
    private static final String ATTR_ROLE_CODE = "roleCode";
    private static final String ATTR_USERNAME = "username";

    private final JwtUtil jwtUtil;
    private final RedisUtil redisUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }
        String token = servletRequest.getServletRequest().getParameter("token");
        if (!StringUtils.hasText(token)) {
            log.warn("WebSocket 握手失败：缺少 token");
            return false;
        }
        try {
            Claims claims = jwtUtil.parse(token);
            Long userId = jwtUtil.getUserId(claims);
            String jti = jwtUtil.getJti(claims);
            if (jti != null && redisUtil.stateHasKey(RedisKeys.authBlack(jti))) {
                log.warn("WebSocket 握手失败：token 已注销");
                return false;
            }
            String cachedToken = redisUtil.stateGet(RedisKeys.authToken(userId));
            if (cachedToken != null && !cachedToken.equals(token)) {
                log.warn("WebSocket 握手失败：token 已在别处失效，userId={}", userId);
                return false;
            }
            attributes.put(ATTR_USER_ID, userId);
            attributes.put(ATTR_ROLE_CODE, jwtUtil.getRoleCode(claims));
            attributes.put(ATTR_USERNAME, jwtUtil.getUsername(claims));
            return true;
        } catch (Exception e) {
            log.warn("WebSocket 握手失败：token 解析异常，{}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 握手完成后无需处理
    }
}
