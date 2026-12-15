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

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    private User(String email, String password, String nickname, String profileImage, Role role) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
        this.profileImage = profileImage;
        this.role = role == null ? Role.USER : role;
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

    /** 화면에 보여줄 프로필 사진 주소 (미등록 시 기본 이미지) */
    public String getProfileImageOrDefault() {
        return profileImage == null ? ProfileImageStore.DEFAULT_IMAGE : profileImage;
    }
}
