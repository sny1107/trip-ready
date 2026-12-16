package com.tripready.domain.travel.dto;

import java.time.LocalDateTime;

public record VisaEntryCardResponse(
        String countryCode,
        String countryName,
        int stayDays,

        // 상단 배지용
        boolean visaRequired,          // true: 비자 발급 필요, false: 무비자 가능
        String visaBadgeText,          // 예: "무비자 가능 (최대 90일)" 또는 "비자 발급 필요"
        String passportBadgeText,      // 예: "여권 유효기간 6개월 이상 필수"

        // [카드 1] 비자 여부 및 종류
        String visaHeadline,           // 예: "무비자 입국 가능 (최대 90일)"
        String visaDetail,             // 예: "4일 일정은 비자 불필요 · 일반여권 기준 무비자 90일 허용"

        // [카드 2] 필수 입국 서류 및 체크
        String entryHeadline,          // 예: "Visit Japan Web 사전 등록 권장" 또는 기본 안내
        String entryDetail,            // 예: "여권 유효기간 6개월 이상 권장 · 왕복 또는 제3국행 항공권 소지 필수"

        LocalDateTime updatedAt
) {
}