package com.tripready.domain.admin.dto;

import java.util.List;

/**
 * 관리자 - 신규 서비스 지역(도시) 등록 요청 DTO
 * (취항 운항 확인 여부 is_operating 은 공항 API 전용이므로 입력받지 않고 비행시간만 입력 가능)
 */
public record AdminCityCreateRequest(
        String countryCode,
        String cityName,
        String mainAirportCode,
        String mainAirportName,
        String consulateContact,
        String cityTags,
        List<RouteFlightTimeInput> routeFlightTimes
) {
    public record RouteFlightTimeInput(
            String depAirportCode,
            Integer avgFlightMinutes
    ) {
    }
}
