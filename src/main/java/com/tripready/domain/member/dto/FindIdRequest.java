package com.tripready.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 아이디(이메일) 찾기: 실명 + 생년월일 */
@Getter
@Setter
public class FindIdRequest {

    @NotBlank(message = "이름을 입력해 주세요.")
    private String name;

    @NotNull(message = "생년월일을 입력해 주세요.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;
}
