package com.tripready.domain.member.controller;

import com.tripready.domain.member.dto.DuplicateCheckResponse;
import com.tripready.domain.member.service.LoginUser;
import com.tripready.domain.member.service.MemberService;
import com.tripready.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 회원가입 화면에서 JS fetch 로 호출하는 중복확인 API */
@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberApiController {

    private final MemberService memberService;

    // GET /api/members/check-nickname?nickname=여행자
    // 로그인한 상태(마이페이지)에서는 자기 닉네임을 '사용 가능'으로 응답합니다.
    @GetMapping("/check-nickname")
    public ApiResponse<DuplicateCheckResponse> checkNickname(@RequestParam(defaultValue = "") String nickname,
                                                            @AuthenticationPrincipal LoginUser loginUser) {
        String current = loginUser == null ? null : loginUser.getNickname();
        return ApiResponse.ok(memberService.checkNickname(nickname, current));
    }

    // GET /api/members/check-email?email=a@b.com
    @GetMapping("/check-email")
    public ApiResponse<DuplicateCheckResponse> checkEmail(@RequestParam(defaultValue = "") String email) {
        return ApiResponse.ok(memberService.checkEmail(email));
    }
}
