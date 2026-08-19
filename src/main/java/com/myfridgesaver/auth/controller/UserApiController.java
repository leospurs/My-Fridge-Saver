package com.myfridgesaver.auth.controller;

import com.myfridgesaver.auth.domain.User;
import com.myfridgesaver.auth.dto.AccessTokenResponse;
import com.myfridgesaver.auth.dto.LoginRequest;
import com.myfridgesaver.auth.dto.RefreshRequest;
import com.myfridgesaver.auth.dto.SignUpRequest;
import com.myfridgesaver.auth.dto.SignUpResponse;
import com.myfridgesaver.auth.dto.TokenResponse;
import com.myfridgesaver.auth.exception.InvalidTokenException;
import com.myfridgesaver.auth.jwt.JwtTokenProvider;
import com.myfridgesaver.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RequestMapping("/api/auth")
@RestController
public class UserApiController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    /*
    * 회원가입
    * param SignUpRequest
    * return ResponseEntity<SignUpResponse>
    */
    @PostMapping("/signup")
    public ResponseEntity<SignUpResponse> signUp(@Valid @RequestBody SignUpRequest request) {
        User user = userService.signUp(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(SignUpResponse.from(user));
    }

    /*
     * 로그인
     * param LoginRequest
     * return ResponseEntity<TokenResponse>
     */
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        String accessToken = jwtTokenProvider.createAccessToken(request.email());
        String refreshToken = jwtTokenProvider.createRefreshToken(request.email());
        return ResponseEntity.ok(TokenResponse.of(
                accessToken, refreshToken, jwtTokenProvider.getAccessTokenValidityInMilliseconds()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AccessTokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        String refreshToken = request.refreshToken();

        if (!jwtTokenProvider.validateRefreshToken(refreshToken)) {
            throw new InvalidTokenException("유효하지 않거나 만료된 리프레시 토큰입니다.");
        }

        String accessToken = jwtTokenProvider.createAccessToken(jwtTokenProvider.getEmail(refreshToken));
        return ResponseEntity.ok(AccessTokenResponse.of(
                accessToken, jwtTokenProvider.getAccessTokenValidityInMilliseconds()));
    }
}
