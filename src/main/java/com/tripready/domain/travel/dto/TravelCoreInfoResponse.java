package com.tripready.domain.travel.dto;

import com.tripready.domain.airport.dto.AirportRouteResponse;
import com.tripready.domain.exchange.dto.ExchangeRateResponse;

/**
 * 메인 여행 정보 조회 (요약 배너 + 항목별 핵심 안내 6개 카드 + 현지 통신 안내) 통합 응답 DTO
 */
public record TravelCoreInfoResponse(
        String countryCode,
        String countryName,
        String countryEngName,
        Long cityId,
        String cityName,
        int stayDays,
        String currencyCode,
        VisaEntryCardResponse visaEntry,
        ExchangeRateResponse exchangeRate,
        AirportRouteResponse airport,
        TravelAlertCardResponse travelAlert,
        LocalBasicInfoResponse localBasic,
        TelecomInfoResponse telecom
) {
    public record LocalBasicInfoResponse(
            String language,
            Integer timeDiffHours,
            String timeDiffDisplay,
            String voltage
    ) {
    }

    public record TelecomInfoResponse(
            boolean internetRestricted,
            int esimEstimatedPrice,
            String esimSummary,
            String roamingSummary,
            String usimSummary,
            String usimDesc,
            String wifiSummary,
            String tipText
    ) {
    }
}
