package com.tripready.domain.member.service;

import com.tripready.domain.member.dto.FindPasswordRequest;
import com.tripready.domain.member.entity.SecurityQuestion;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 아이디(이메일) 찾기, 비밀번호 찾기.
 * - 아이디 찾기: 실명 + 생년월일 → 일부를 가린 이메일 (같은 사람이 여럿이면 모두)
 * - 비밀번호 찾기: 이메일 + 실명 + 생년월일 + 보안 질문·답 → 새 비밀번호로 변경
 * 소셜 로그인 회원은 비밀번호가 없어서 대상이 아닙니다.
 */
@Service
@RequiredArgsConstructor
public class AccountRecoveryService {

    /** 아이디 찾기 결과: false = 가려서(eh***@naver.com), true = 전부 보여 주기 */
    static final boolean SHOW_FULL_EMAIL = false;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RecoveryAttemptLimiter limiter;

    /** clientKey: 요청한 사람을 구분하는 값 (IP 주소) */
    @Transactional(readOnly = true)
    public List<String> findEmails(String name, LocalDate birthDate, String clientKey) {
        String key = "find-id:" + clientKey;
        if (limiter.isLocked(key)) {
            throw new CustomException(ErrorCode.RECOVERY_LOCKED);
        }
        List<User> users = userRepository.findAllByNameAndBirthDate(MemberService.normalizeName(name), birthDate)
                .stream()
                .filter(u -> !u.isSocial())
                .toList();
        if (users.isEmpty()) {
            limiter.fail(key);
            throw new CustomException(ErrorCode.RECOVERY_NOT_FOUND);
        }
        return users.stream()
                .map(u -> SHOW_FULL_EMAIL ? u.getEmail() : maskEmail(u.getEmail()))
                .toList();
    }

    @Transactional
    public void resetPassword(FindPasswordRequest request) {
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase(Locale.ROOT);
        String key = "find-pw:" + email;
        if (limiter.isLocked(key)) {
            throw new CustomException(ErrorCode.RECOVERY_LOCKED);
        }
        if (!request.getNewPassword().equals(request.getNewPasswordConfirm())) {
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null && user.isSocial()) {
            throw new CustomException(ErrorCode.RECOVERY_SOCIAL);
        }
        boolean matches = user != null
                && user.hasRecoveryInfo()
                && Objects.equals(user.getName(), MemberService.normalizeName(request.getName()))
                && Objects.equals(user.getBirthDate(), request.getBirthDate())
                && user.getSecurityQuestion() == request.getSecurityQuestion()
                && passwordEncoder.matches(SecurityQuestion.normalizeAnswer(request.getSecurityAnswer()),
                                           user.getSecurityAnswer());
        if (!matches) {
            limiter.fail(key);
            throw new CustomException(ErrorCode.RECOVERY_MISMATCH);
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.SAME_PASSWORD);
        }
        user.changePassword(passwordEncoder.encode(request.getNewPassword()));
        limiter.success(key);
    }

    /** ehdy1@naver.com → eh***@naver.com (앞 2글자만 보여 줌, 짧으면 1글자) */
    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        String local = email.substring(0, at);
        int keep = local.length() <= 2 ? 1 : 2;
        return local.substring(0, keep) + "*".repeat(Math.max(3, local.length() - keep)) + email.substring(at);
    }
}
