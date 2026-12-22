package com.tripready.domain.admin.dto;

import com.tripready.domain.member.entity.User;

/** 회원 목록 탭: 전체 / 일반(이메일) 가입 / 소셜 가입 */
public enum AdminMemberFilter {
    ALL, LOCAL, SOCIAL;

    /** 주소의 ?type=local 같은 값을 enum으로 바꿈 (잘못된 값이면 전체) */
    public static AdminMemberFilter from(String value) {
        if (value == null) return ALL;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL;
        }
    }

    public boolean matches(User user) {
        return switch (this) {
            case ALL -> true;
            case LOCAL -> !user.isSocial();
            case SOCIAL -> user.isSocial();
        };
    }
}