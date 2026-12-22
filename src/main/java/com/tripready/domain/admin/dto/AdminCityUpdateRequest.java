package com.tripready.domain.admin.dto;

import com.tripready.domain.admin.dto.AdminCityCreateRequest.RouteFlightTimeInput;

import java.util.List;

/**
 * 관리자 - 기존 서비스 지역(도시) 및 노선 평균 비행시간 수정 요청 DTO
 * (취항 운항 확인 여부 is_operating 및 last_confirmed_at 은 공항 API 전용이므로 수정 불가)
 */
public record AdminCityUpdateRequest(
        String cityName,
        String mainAirportCode,
        String mainAirportName,
        String consulateContact,
        String cityTags,
        List<RouteFlightTimeInput> routeFlightTimes
) {
}
