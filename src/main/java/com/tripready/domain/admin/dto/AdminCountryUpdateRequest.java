package com.tripready.domain.admin.dto;

/**
 * 관리자 - 기존 서비스 국가 직접 관리 항목 수정 요청 DTO
 * (API로 수집되는 비자 일수/요약, 여행경보 단계/비고, 환율 시세는 수정 대상에서 제외)
 */
public record AdminCountryUpdateRequest(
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
