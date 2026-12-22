package com.tripready.domain.member.service;

import com.tripready.domain.member.dto.DuplicateCheckResponse;
import com.tripready.domain.member.dto.PasswordChangeRequest;
import com.tripready.domain.member.dto.ProfileUpdateRequest;
import com.tripready.domain.member.dto.RecoveryInfoUpdateRequest;
import com.tripready.domain.member.dto.SignupRequest;
import com.tripready.domain.member.dto.WithdrawRequest;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.SecurityQuestion;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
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
                .termsAgreedAt(LocalDateTime.now())   // SignupRequest 에서 동의 여부는 이미 검사됨
                .name(normalizeName(request.getName()))
                .birthDate(request.getBirthDate())
                .gender(request.getGender())
                .securityQuestion(request.getSecurityQuestion())
                .securityAnswer(passwordEncoder.encode(SecurityQuestion.normalizeAnswer(request.getSecurityAnswer())))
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
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    /** 닉네임·프로필 사진 수정. 바뀐 회원 정보를 돌려줍니다. */
    @Transactional
    public User updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = getUser(userId);
        String nickname = request.getNickname().trim();

        if (!nickname.equals(user.getNickname()) && userRepository.existsByNickname(nickname)) {
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        }

        String oldImage = user.getProfileImage();
        String newImage = profileImageStore.save(request.getProfileImage());   // 안 올렸으면 null

        user.updateNickname(nickname);
        boolean imageChanged = false;
        if (newImage != null) {
            user.updateProfileImage(newImage);
            imageChanged = true;
        } else if (request.isRemoveImage()) {
            user.updateProfileImage(null);
            imageChanged = true;
        }

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            profileImageStore.delete(newImage);
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        } catch (RuntimeException e) {
            profileImageStore.delete(newImage);
            throw e;
        }

        // 이전 사진 파일은 DB 반영이 확정된 뒤에 지웁니다.
        if (imageChanged && oldImage != null) {
            deleteAfterCommit(oldImage);
        }
        return user;
    }

    /** 비밀번호 변경. 바뀐 회원 정보를 돌려줍니다. */
    @Transactional
    public User changePassword(Long userId, PasswordChangeRequest request) {
        User user = getUser(userId);
        if (user.isSocial()) {
            throw new CustomException(ErrorCode.SOCIAL_NO_PASSWORD);
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.WRONG_CURRENT_PASSWORD);
        }
        if (!request.getNewPassword().equals(request.getNewPasswordConfirm())) {
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.SAME_PASSWORD);
        }
        user.changePassword(passwordEncoder.encode(request.getNewPassword()));
        return user;
    }

    /**
     * 회원 탈퇴: 비밀번호 확인 후 회원 정보와 프로필 사진을 지웁니다.
     * ※ 나중에 북마크·공지사항처럼 users 를 참조하는 테이블이 생기면,
     *    그 데이터를 먼저 지우거나 FK 에 ON DELETE CASCADE 를 걸어야 탈퇴가 됩니다.
     */
    @Transactional
    public void withdraw(Long userId, WithdrawRequest request) {
        User user = getUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new CustomException(ErrorCode.ADMIN_CANNOT_WITHDRAW);
        }
        // 이메일 가입 회원만 비밀번호 확인 (소셜 회원은 비밀번호가 없음)
        if (!user.isSocial()) {
            String pw = request.getPassword();
            if (pw == null || pw.isBlank() || !passwordEncoder.matches(pw, user.getPassword())) {
                throw new CustomException(ErrorCode.WRONG_CURRENT_PASSWORD);
            }
        }
        String image = user.getProfileImage();
        userRepository.delete(user);
        userRepository.flush();
        if (image != null) {
            deleteAfterCommit(image);
        }
    }

    /** 마이페이지: 아이디·비밀번호 찾기 정보 등록/수정 (현재 비밀번호 확인 필요) */
    @Transactional
    public void updateRecoveryInfo(Long userId, RecoveryInfoUpdateRequest request) {
        User user = getUser(userId);
        if (user.isSocial()) {
            throw new CustomException(ErrorCode.SOCIAL_NO_PASSWORD);
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.WRONG_CURRENT_PASSWORD);
        }
        user.updateRecoveryInfo(
                normalizeName(request.getName()),
                request.getBirthDate(),
                request.getGender(),
                request.getSecurityQuestion(),
                passwordEncoder.encode(SecurityQuestion.normalizeAnswer(request.getSecurityAnswer())));
    }

    /** 이름 앞뒤 공백 제거, 가운데 여러 칸 공백은 한 칸으로 */
    public static String normalizeName(String name) {
        return name == null ? null : name.trim().replaceAll("\\s+", " ");
    }

    @Transactional(readOnly = true)
    public DuplicateCheckResponse checkNickname(String nickname) {
        return checkNickname(nickname, null);
    }

    /** currentNickname: 로그인한 사람의 지금 닉네임 (마이페이지에서 자기 닉네임은 '사용 가능'으로 처리) */
    @Transactional(readOnly = true)
    public DuplicateCheckResponse checkNickname(String nickname, String currentNickname) {
        String value = nickname == null ? "" : nickname.trim();
        if (!value.matches(SignupRequest.NICKNAME_REGEX)) {
            return new DuplicateCheckResponse(false, SignupRequest.NICKNAME_MESSAGE);
        }
        if (value.equals(currentNickname)) {
            return new DuplicateCheckResponse(true, "현재 사용 중인 닉네임입니다.");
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

    private void deleteAfterCommit(String imageUrl) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    profileImageStore.delete(imageUrl);
                }
            });
        } else {
            profileImageStore.delete(imageUrl);
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
