package com.tripready.domain.member.dto;

/** 중복확인 API 응답: {"available":true, "message":"사용 가능한 닉네임입니다."} */
public record DuplicateCheckResponse(boolean available, String message) {
}
