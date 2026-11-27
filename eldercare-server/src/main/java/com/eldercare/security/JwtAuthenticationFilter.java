package com.eldercare.security;

import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.util.JwtUtil;
import com.eldercare.common.util.LoginUser;
import com.eldercare.common.util.RedisUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Date;
import java.util.List;

/**
 * JWT 认证过滤器。
 * <p>无 token 或解析失败时放行，由 Security 的 EntryPoint 返回 401；校验通过后写入 SecurityContext。
 * 剩余有效期不足一半时做滑动续期。</p>
 */
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";
    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtUtil jwtUtil;
    private final RedisUtil redisUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil, RedisUtil redisUtil) {
        this.jwtUtil = jwtUtil;
        this.redisUtil = redisUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HEADER_AUTHORIZATION);
        if (header == null || !header.startsWith(TOKEN_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(TOKEN_PREFIX.length()).trim();
        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        Claims claims;
        try {
            claims = jwtUtil.parse(token);
        } catch (BizException e) {
            filterChain.doFilter(request, response);
            return;
        }

        Long userId;
        try {
            userId = jwtUtil.getUserId(claims);
        } catch (BizException e) {
            filterChain.doFilter(request, response);
            return;
        }

        // 已登出的 token 不再认证
        String jti = jwtUtil.getJti(claims);
        if (jti != null && redisUtil.stateHasKey(RedisKeys.authBlack(jti))) {
            filterChain.doFilter(request, response);
            return;
        }

        // 单点登录校验：Redis 中 token 与当前不一致说明已在别处登录；Redis 不可用时降级只信 JWT
        String cachedToken = redisUtil.stateGet(RedisKeys.authToken(userId));
        if (cachedToken != null && !cachedToken.equals(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        String roleCode = jwtUtil.getRoleCode(claims);
        LoginUser loginUser = new LoginUser(userId, jwtUtil.getUsername(claims), roleCode, null);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                loginUser, null, List.of(new SimpleGrantedAuthority(ROLE_PREFIX + roleCode)));
        authentication.setDetails(userId);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // 滑动续期：剩余有效期不足一半时刷新 token key
        Date expiration = claims.getExpiration();
        if (expiration != null) {
            long remainingSeconds = (expiration.getTime() - System.currentTimeMillis()) / 1000;
            if (remainingSeconds > 0 && remainingSeconds < jwtUtil.getExpireSeconds() / 2) {
                redisUtil.stateSet(RedisKeys.authToken(userId), token, Duration.ofSeconds(jwtUtil.getExpireSeconds()));
            }
        }

        filterChain.doFilter(request, response);
    }
}
