package com.tripready.domain.member.dto;

import com.tripready.domain.member.entity.Gender;
import com.tripready.domain.member.entity.SecurityQuestion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 마이페이지: 아이디·비밀번호 찾기 정보 등록/수정 (예전 회원도 여기서 등록) */
@Getter
@Setter
public class RecoveryInfoUpdateRequest {

    @NotBlank(message = "이름을 입력해 주세요.")
    @Pattern(regexp = SignupRequest.NAME_REGEX, message = SignupRequest.NAME_MESSAGE)
    private String name;

    @NotNull(message = "생년월일을 입력해 주세요.")
    @Past(message = "생년월일이 올바르지 않습니다.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @NotNull(message = "성별을 선택해 주세요.")
    private Gender gender;

    @NotNull(message = "보안 질문을 선택해 주세요.")
    private SecurityQuestion securityQuestion;

    @NotBlank(message = "보안 질문의 답을 입력해 주세요.")
    @Size(max = 50, message = "보안 질문의 답은 50자 이하로 입력해 주세요.")
    private String securityAnswer;

    @NotBlank(message = "현재 비밀번호를 입력해 주세요.")
    private String currentPassword;
}
