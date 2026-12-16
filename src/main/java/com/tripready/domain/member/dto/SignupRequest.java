package com.tripready.domain.member.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

/** 회원가입 폼 값. 화면의 input name 과 필드명이 같아야 합니다. */
@Getter
@Setter
public class SignupRequest {

    public static final String NICKNAME_REGEX = "^[가-힣a-zA-Z0-9_]{2,12}$";
    public static final String NICKNAME_MESSAGE = "닉네임은 한글·영문·숫자·밑줄(_)로 2~12자 입력해 주세요.";
    public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,20}$";
    public static final String PASSWORD_MESSAGE = "비밀번호는 영문과 숫자를 포함해 8~20자로 입력해 주세요.";

    @NotBlank(message = "이메일을 입력해 주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 100, message = "이메일은 100자 이하로 입력해 주세요.")
    private String email;

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
    private String password;

    @NotBlank(message = "비밀번호 확인을 입력해 주세요.")
    private String passwordConfirm;

    @NotBlank(message = "닉네임을 입력해 주세요.")
    @Pattern(regexp = NICKNAME_REGEX, message = NICKNAME_MESSAGE)
    private String nickname;

    /** 선택 항목: 올리지 않으면 기본 이미지 */
    private MultipartFile profileImage;

    /** 필수: 이용약관 동의 */
    @AssertTrue(message = "이용약관에 동의해 주세요.")
    private boolean agreeTerms;

    /** 필수: 개인정보 수집·이용 동의 */
    @AssertTrue(message = "개인정보 수집·이용에 동의해 주세요.")
    private boolean agreePrivacy;
}
