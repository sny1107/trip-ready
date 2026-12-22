package com.tripready.domain.travel.dto;

import java.time.LocalDateTime;

public record TravelAlertCardResponse(
        String countryCode,
        String countryName,

        // 상단 배지 및 색상 분기용
        boolean safe,                   // true: 경보 없음(초록), false: 경보 발령(노랑/빨강)
        String alertBadgeText,          // 예: "여행경보: 안전 (경보 없음)" 또는 "여행경보: 2단계 (여행자제)"

        // [카드] 외교부 여행경보 단계
        String alertHeadline,           // 예: "경보 없음 (전 지역 안전)" 또는 "2단계 여행자제 (전 지역)"
        String alertLevel,              // 예: "경보 없음", "1단계 (여행유의)", "2단계 (여행자제)"
        String alertRemark,             // 예: "전 지역 안전", "전 지역", "일부 지역"
        String embassyContact,          // 예: "주오사카 대한민국 총영사관: +81-6-6213-1401"
        String consularCallCenter,      // 공통 고정: "외교부 영사콜센터: +82-2-3210-0404"
        String dangMapUrl,              // 위험지도 이미지 URL (없으면 null)

        LocalDateTime updatedAt
) {
}