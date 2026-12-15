package com.tripready.domain.member.controller;

import com.tripready.domain.member.dto.DuplicateCheckResponse;
import com.tripready.domain.member.service.MemberService;
import com.tripready.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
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
    @GetMapping("/check-nickname")
    public ApiResponse<DuplicateCheckResponse> checkNickname(@RequestParam(defaultValue = "") String nickname) {
        return ApiResponse.ok(memberService.checkNickname(nickname));
    }

    // GET /api/members/check-email?email=a@b.com
    @GetMapping("/check-email")
    public ApiResponse<DuplicateCheckResponse> checkEmail(@RequestParam(defaultValue = "") String email) {
        return ApiResponse.ok(memberService.checkEmail(email));
    }
}
