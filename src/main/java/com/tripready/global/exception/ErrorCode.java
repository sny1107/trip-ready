package com.tripready.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** 팀 공통 에러 코드. 도메인별 코드는 아래에 이어서 추가합니다. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."),

    // 회원
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "비밀번호 확인이 일치하지 않습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."),
    WRONG_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "새 비밀번호가 현재 비밀번호와 같습니다."),
    SOCIAL_NO_PASSWORD(HttpStatus.BAD_REQUEST, "소셜 로그인 회원은 비밀번호를 바꿀 수 없습니다."),
    RECOVERY_NOT_FOUND(HttpStatus.NOT_FOUND, "일치하는 회원 정보가 없습니다."),
    RECOVERY_MISMATCH(HttpStatus.BAD_REQUEST, "입력한 정보가 회원 정보와 일치하지 않습니다."),
    RECOVERY_SOCIAL(HttpStatus.BAD_REQUEST, "소셜 로그인으로 가입한 계정입니다. 가입한 서비스(구글·네이버·카카오)로 로그인해 주세요."),
    RECOVERY_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "여러 번 틀려서 잠시 막혔습니다. 5분 뒤에 다시 시도해 주세요."),
    ADMIN_CANNOT_WITHDRAW(HttpStatus.BAD_REQUEST, "관리자 계정은 탈퇴할 수 없습니다."),

    // 파일
    INVALID_IMAGE(HttpStatus.BAD_REQUEST, "프로필 사진은 JPG, PNG, GIF, WEBP 이미지만 올릴 수 있습니다."),
    FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "파일 저장에 실패했습니다.");

    private final HttpStatus status;
    private final String message;
}
