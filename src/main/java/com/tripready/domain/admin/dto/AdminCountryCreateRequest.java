package com.tripready.domain.admin.dto;

/**
 * 관리자 - 신규 서비스 국가 등록 요청 DTO
 * (외교부 비자·여행경보·실시간 환율 등 API 수집 필드는 포함하지 않음)
 */
public record AdminCountryCreateRequest(
        String countryCode,
        String countryName,
        String countryEngName,
        String currencyCode,
        String currencyName,
        Integer currencyBaseUnit,
        String entryRequirements,
        Integer passportValidityMonths,
        String embassyContact,
        String language,
        Integer timeDiffHours,
        String voltage,
        Boolean internetRestricted,
        Integer esimDailyPrice,
        String roamingSummary,
        String usimSummary,
        String wifiSummary,
        String telecomTip
) {
}
