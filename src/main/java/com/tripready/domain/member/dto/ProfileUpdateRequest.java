package com.tripready.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

/** 마이페이지 프로필 수정 폼 값 */
@Getter
@Setter
public class ProfileUpdateRequest {

    @NotBlank(message = "닉네임을 입력해 주세요.")
    @Pattern(regexp = SignupRequest.NICKNAME_REGEX, message = SignupRequest.NICKNAME_MESSAGE)
    private String nickname;

    /** 새 사진 (선택). 올리면 기존 사진을 바꿉니다. */
    private MultipartFile profileImage;

    /** 체크하면 사진을 지우고 기본 이미지로 돌아갑니다. (새 사진을 같이 올리면 새 사진이 우선) */
    private boolean removeImage;
}
