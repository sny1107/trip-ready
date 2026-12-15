package com.tripready.domain.member.service;

import com.tripready.domain.member.dto.DuplicateCheckResponse;
import com.tripready.domain.member.dto.SignupRequest;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.global.common.ProfileImageStore;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileImageStore profileImageStore;

    /** 회원가입. 성공하면 새 회원 id 를 돌려줍니다. */
    @Transactional
    public Long signup(SignupRequest request) {
        String email = normalizeEmail(request.getEmail());
        String nickname = request.getNickname().trim();

        if (!request.getPassword().equals(request.getPasswordConfirm())) {
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        }
        if (userRepository.existsByEmail(email)) {
            throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
        }
        if (userRepository.existsByNickname(nickname)) {
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        }

        // 중복 검사를 통과한 뒤에 사진을 저장해야 쓸모없는 파일이 남지 않습니다.
        String imageUrl = profileImageStore.save(request.getProfileImage());

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .nickname(nickname)
                .profileImage(imageUrl)
                .role(Role.USER)
                .build();
        try {
            return userRepository.saveAndFlush(user).getId();
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 닉네임·이메일로 가입한 경우 DB UNIQUE 제약에서 걸림
            profileImageStore.delete(imageUrl);
            throw new CustomException(userRepository.existsByEmail(email)
                    ? ErrorCode.DUPLICATE_EMAIL : ErrorCode.DUPLICATE_NICKNAME);
        } catch (RuntimeException e) {
            profileImageStore.delete(imageUrl);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public DuplicateCheckResponse checkNickname(String nickname) {
        String value = nickname == null ? "" : nickname.trim();
        if (!value.matches(SignupRequest.NICKNAME_REGEX)) {
            return new DuplicateCheckResponse(false, "닉네임은 한글·영문·숫자·밑줄(_)로 2~12자 입력해 주세요.");
        }
        if (userRepository.existsByNickname(value)) {
            return new DuplicateCheckResponse(false, ErrorCode.DUPLICATE_NICKNAME.getMessage());
        }
        return new DuplicateCheckResponse(true, "사용 가능한 닉네임입니다.");
    }

    @Transactional(readOnly = true)
    public DuplicateCheckResponse checkEmail(String email) {
        String value = normalizeEmail(email);
        if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return new DuplicateCheckResponse(false, "이메일 형식이 올바르지 않습니다.");
        }
        if (userRepository.existsByEmail(value)) {
            return new DuplicateCheckResponse(false, ErrorCode.DUPLICATE_EMAIL.getMessage());
        }
        return new DuplicateCheckResponse(true, "사용 가능한 이메일입니다.");
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
