package com.tripready.domain.member.entity;

import com.tripready.global.common.ProfileImageStore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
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

    /** 실명 (아이디·비밀번호 찾기용, 소셜 회원·예전 회원은 비어 있을 수 있음) */
    @Column(length = 20)
    private String name;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    /** 비밀번호 찾기용 보안 질문 */
    @Enumerated(EnumType.STRING)
    @Column(name = "security_question", length = 30)
    private SecurityQuestion securityQuestion;

    /** 보안 질문 답 (비밀번호처럼 BCrypt 로 암호화해서 저장) */
    @Column(name = "security_answer")
    private String securityAnswer;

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
                 LocalDateTime termsAgreedAt, AuthProvider provider, String providerId,
                 String name, LocalDate birthDate, Gender gender,
                 SecurityQuestion securityQuestion, String securityAnswer) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
        this.profileImage = profileImage;
        this.role = role == null ? Role.USER : role;
        this.termsAgreedAt = termsAgreedAt;
        this.provider = provider == null ? AuthProvider.LOCAL : provider;
        this.providerId = providerId;
        this.name = name;
        this.birthDate = birthDate;
        this.gender = gender;
        this.securityQuestion = securityQuestion;
        this.securityAnswer = securityAnswer;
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

    /** 아이디·비밀번호 찾기 정보 등록/수정 (보안 질문 답은 암호화된 값) */
    public void updateRecoveryInfo(String name, LocalDate birthDate, Gender gender,
                                   SecurityQuestion securityQuestion, String encodedAnswer) {
        this.name = name;
        this.birthDate = birthDate;
        this.gender = gender;
        this.securityQuestion = securityQuestion;
        this.securityAnswer = encodedAnswer;
    }

    /** 아이디·비밀번호 찾기에 필요한 정보가 다 있는지 */
    public boolean hasRecoveryInfo() {
        return name != null && birthDate != null && securityQuestion != null && securityAnswer != null;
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

    // ===== 관리자 기능 (회원 제재 · 권한 변경) =====

    /** 관리자 제재: 이 계정은 로그인할 수 없게 됩니다. */
    public void suspend() {                       // ← 추가
        this.enabled = false;
    }

    /** 제재 해제 */
    public void activate() {                      // ← 추가
        this.enabled = true;
    }

    /** 권한 변경 (USER ↔ ADMIN) */
    public void changeRole(Role role) {           // ← 추가
        this.role = role;
    }
}