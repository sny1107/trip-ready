package com.tripready.domain.member.dto;

import com.tripready.domain.member.entity.User;

import java.time.LocalDateTime;

/** 마이페이지 프로필 카드에 보여줄 정보 */
public record MyProfileResponse(String email, String nickname, String profileImage,
                                boolean hasCustomImage, String role, LocalDateTime createdAt,
                                boolean social, String providerLabel) {

    public static MyProfileResponse from(User user) {
        return new MyProfileResponse(
                user.getEmail(),
                user.getNickname(),
                user.getProfileImageOrDefault(),
                user.getProfileImage() != null,
                user.getRole().name(),
                user.getCreatedAt(),
                user.isSocial(),
                user.getProviderOrLocal().label());
    }
}
