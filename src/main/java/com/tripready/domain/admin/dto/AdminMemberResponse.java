package com.tripready.domain.admin.dto;

import com.tripready.domain.member.entity.AuthProvider;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;

import java.time.LocalDateTime;

/** 관리자 회원 목록 한 줄 */
public record AdminMemberResponse(
        Long id,
        String email,
        String nickname,
        String name,
        String profileImage,
        Role role,
        boolean enabled,
        AuthProvider provider,
        boolean social,
        LocalDateTime createdAt
) {
    public static AdminMemberResponse from(User user) {
        return new AdminMemberResponse(
                user.getId(),
                user.getEmail(),
                user.getNickname(),
                user.getName(),
                user.getProfileImageOrDefault(),
                user.getRole(),
                user.isEnabled(),
                user.getProviderOrLocal(),
                user.isSocial(),
                user.getCreatedAt()
        );
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}