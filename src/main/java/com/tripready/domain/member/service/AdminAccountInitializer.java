package com.tripready.domain.member.service;

import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * application-secret.yml 에 app.admin.email / password 가 있으면,
 * 서버 시작 시 관리자 계정이 하나도 없을 때만 자동으로 만들어 줍니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.admin", name = {"email", "password"})
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String email;

    @Value("${app.admin.password}")
    private String password;

    @Value("${app.admin.nickname:관리자}")
    private String nickname;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByRole(Role.ADMIN) || userRepository.existsByEmail(normalized)) {
            return;
        }
        userRepository.save(User.builder()
                .email(normalized)
                .password(passwordEncoder.encode(password))
                .nickname(nickname)
                .role(Role.ADMIN)
                .build());
        log.info("관리자 계정을 만들었습니다: {}", normalized);
    }
}
