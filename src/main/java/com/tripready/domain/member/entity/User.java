package com.tripready.domain.member.entity;

import com.tripready.global.common.ProfileImageStore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** users 테이블: 일반 회원과 관리자를 role 컬럼으로 구분합니다. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;      // BCrypt 로 암호화된 값만 저장

    @Column(nullable = false, unique = true, length = 20)
    private String nickname;

    @Column(name = "profile_image")
    private String profileImage;  // null 이면 기본 이미지 사용

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    @Column(nullable = false)
    private boolean enabled;

    /** 가입 방법 (비어 있으면 이메일 가입 = LOCAL 로 취급) */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private AuthProvider provider;

    /** 소셜 서비스가 주는 회원 번호 (이메일 가입은 비어 있음) */
    @Column(name = "provider_id", length = 100)
    private String providerId;

    /** 약관 동의 시각 (회원가입 때 저장, 관리자 자동 생성 계정은 비어 있음) */
    @Column(name = "terms_agreed_at")
    private LocalDateTime termsAgreedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    private User(String email, String password, String nickname, String profileImage, Role role,
                 LocalDateTime termsAgreedAt, AuthProvider provider, String providerId) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
        this.profileImage = profileImage;
        this.role = role == null ? Role.USER : role;
        this.termsAgreedAt = termsAgreedAt;
        this.provider = provider == null ? AuthProvider.LOCAL : provider;
        this.providerId = providerId;
        this.enabled = true;
    }

    public void updateNickname(String nickname) {
        this.nickname = nickname;
    }

    /** null 을 넣으면 기본 이미지로 돌아갑니다. */
    public void updateProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    /** 반드시 암호화된 비밀번호를 넣어야 합니다. */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    /** 예전 회원처럼 provider 가 비어 있으면 이메일 가입(LOCAL) */
    public AuthProvider getProviderOrLocal() {
        return provider == null ? AuthProvider.LOCAL : provider;
    }

    /** 소셜 로그인으로 가입한 회원인지 (비밀번호 변경·확인이 필요 없음) */
    public boolean isSocial() {
        return getProviderOrLocal() != AuthProvider.LOCAL;
    }

    /** 화면에 보여줄 프로필 사진 주소 (미등록 시 기본 이미지) */
    public String getProfileImageOrDefault() {
        return profileImage == null ? ProfileImageStore.DEFAULT_IMAGE : profileImage;
    }
}
