package com.ssafy.roomit.config;

import com.ssafy.roomit.common.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 요청 헤더 "Authorization: Bearer {JWT}" 에서 로그인한 사용자 ID를 꺼냅니다. */
@Component
@RequiredArgsConstructor
public class JwtAuth {

    private final JwtUtil jwtUtil;

    public Long requireUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new UnauthorizedException("로그인이 필요합니다 (Authorization: Bearer {JWT})");
        }
        String token = authorization.substring(7).trim();
        if (!jwtUtil.validateToken(token)) {
            throw new UnauthorizedException("토큰이 만료되었거나 올바르지 않습니다");
        }
        return jwtUtil.getUserId(token);
    }
}
