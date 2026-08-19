package com.myfridgesaver.auth.jwt;

import com.myfridgesaver.auth.exception.InvalidTokenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@RequiredArgsConstructor
@Component
public class JwtAuthenticationInterceptor implements HandlerInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = jwtTokenProvider.resolveToken(request.getHeader(HttpHeaders.AUTHORIZATION));

        if (token == null) {
            throw new InvalidTokenException("인증 토큰이 필요합니다.");
        }
        if (!jwtTokenProvider.validateToken(token)) {
            throw new InvalidTokenException("유효하지 않거나 만료된 토큰입니다.");
        }

        Authentication authentication = jwtTokenProvider.getAuthentication(token);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return true;
    }
}