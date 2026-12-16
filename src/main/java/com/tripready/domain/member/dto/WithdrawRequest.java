package com.tripready.domain.member.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 마이페이지 회원 탈퇴 폼 값 */
@Getter
@Setter
public class WithdrawRequest {

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    private String password;

    @AssertTrue(message = "탈퇴 안내를 확인하고 체크해 주세요.")
    private boolean agree;
}
