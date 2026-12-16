package com.tripready.domain.member.service;

import com.tripready.domain.member.dto.SignupRequest;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 소셜 로그인 회원 처리.
 * - 처음이면 자동 가입, 두 번째부터는 같은 회원으로 로그인
 * - 같은 이메일로 이미 다른 방법(이메일 가입 등)으로 가입했으면 막음
 */
@Service
@RequiredArgsConstructor
public class SocialMemberService {

    static final String PLACEHOLDER_EMAIL_DOMAIN = "@social.tripready";
    private static final String DEFAULT_NICKNAME = "여행자";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** 이미 같은 이메일로 다른 방법으로 가입한 경우 */
    public static class EmailAlreadyUsedException extends RuntimeException {
        public EmailAlreadyUsedException() {
            super("이미 같은 이메일로 가입된 계정이 있습니다.");
        }
    }

    @Transactional
    public User loginOrJoin(OAuthAttributes attr) {
        if (attr.providerId() == null) {
            throw new IllegalArgumentException("소셜 회원 번호가 없습니다.");
        }
        return userRepository.findByProviderAndProviderId(attr.provider(), attr.providerId())
                .orElseGet(() -> join(attr));
    }

    private User join(OAuthAttributes attr) {
        String email = attr.email() == null
                ? placeholderEmail(attr)
                : attr.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = User.builder()
                .email(email)
                // 소셜 회원은 비밀번호로 로그인하지 않음: 아무도 모르는 값을 암호화해서 넣어 둠 (password 컬럼은 필수라서)
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .nickname(uniqueNickname(attr.name()))
                .profileImage(attr.profileImage())     // 소셜 프로필 사진 주소 (없으면 기본 이미지)
                .role(Role.USER)
                .termsAgreedAt(LocalDateTime.now())    // 로그인 화면에 "소셜 로그인 시 약관 동의" 안내
                .provider(attr.provider())
                .providerId(attr.providerId())
                .build();
        return userRepository.saveAndFlush(user);
    }

    /** 이메일을 못 받았을 때: kakao_12345@social.tripready (실제 메일 주소 아님) */
    private String placeholderEmail(OAuthAttributes attr) {
        return attr.provider().name().toLowerCase(Locale.ROOT) + "_" + attr.providerId() + PLACEHOLDER_EMAIL_DOMAIN;
    }

    /** 소셜 이름을 닉네임 규칙(한글·영문·숫자·_ 2~12자)에 맞추고, 겹치면 숫자를 붙임 */
    String uniqueNickname(String name) {
        String base = name == null ? "" : name.replaceAll("[^가-힣a-zA-Z0-9_]", "");
        if (base.length() > 12) {
            base = base.substring(0, 12);
        }
        if (base.length() < 2) {
            base = DEFAULT_NICKNAME;
        }
        if (isUsable(base)) {
            return base;
        }
        String prefix = base.length() > 8 ? base.substring(0, 8) : base;
        for (int i = 0; i < 50; i++) {
            String candidate = prefix + ThreadLocalRandom.current().nextInt(1000, 10000);
            if (isUsable(candidate)) {
                return candidate;
            }
        }
        return DEFAULT_NICKNAME + System.currentTimeMillis() % 100000;
    }

    private boolean isUsable(String nickname) {
        return nickname.matches(SignupRequest.NICKNAME_REGEX) && !userRepository.existsByNickname(nickname);
    }
}
