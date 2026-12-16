package com.tripready.domain.member.dto;

import com.tripready.domain.member.entity.SecurityQuestion;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 비밀번호 찾기: 아이디(이메일) + 실명 + 생년월일 + 보안 질문·답 → 새 비밀번호 */
@Getter
@Setter
public class FindPasswordRequest {

    @NotBlank(message = "아이디(이메일)를 입력해 주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @NotBlank(message = "이름을 입력해 주세요.")
    private String name;

    @NotNull(message = "생년월일을 입력해 주세요.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @NotNull(message = "보안 질문을 선택해 주세요.")
    private SecurityQuestion securityQuestion;

    @NotBlank(message = "보안 질문의 답을 입력해 주세요.")
    private String securityAnswer;

    @NotBlank(message = "새 비밀번호를 입력해 주세요.")
    @Pattern(regexp = SignupRequest.PASSWORD_REGEX, message = SignupRequest.PASSWORD_MESSAGE)
    private String newPassword;

    @NotBlank(message = "새 비밀번호 확인을 입력해 주세요.")
    private String newPasswordConfirm;
}
