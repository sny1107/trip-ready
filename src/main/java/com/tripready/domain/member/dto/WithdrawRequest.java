package com.tripready.domain.member.dto;

import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.Setter;

/** 마이페이지 회원 탈퇴 폼 값 */
@Getter
@Setter
public class WithdrawRequest {

    /** 이메일 가입 회원만 입력 (소셜 회원은 비워도 됨, 확인은 서비스에서) */
    private String password;

    @AssertTrue(message = "탈퇴 안내를 확인하고 체크해 주세요.")
    private boolean agree;
}
