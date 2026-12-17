package com.tripready.domain.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 관리자 - 지역(도시) 상세 응답 DTO
 * 도시 직접 관리 항목 + 노선별 [API 운항 확인(읽기 전용) / 평균 비행시간(수정 가능)] 분리
 */
public record AdminCityDetailResponse(
        Long cityId,
        String countryCode,
        String countryName,
        ManualCityInfo manualInfo,
        List<RouteManageItem> routes
) {
    public record ManualCityInfo(
            String cityName,
            String mainAirportCode,
            String mainAirportName,
            String consulateContact,
            String cityTags
    ) {
    }

    public record RouteManageItem(
            Long routeId,
            String depAirportCode,
            String depAirportName,
            String arrAirportCode,
            boolean operating,
            LocalDateTime lastConfirmedAt,
            Integer avgFlightMinutes
    ) {
    }
}
