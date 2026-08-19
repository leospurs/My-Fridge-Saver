package com.myfridgesaver.auth.dto;

import com.myfridgesaver.auth.domain.User;

public record SignUpResponse(
        Long id,
        String email,
        String nickname
) {
    public static SignUpResponse from(User user) {
        return new SignUpResponse(user.getId(), user.getEmail(), user.getNickname());
    }
}
