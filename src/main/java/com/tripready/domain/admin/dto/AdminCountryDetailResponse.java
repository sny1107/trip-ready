package com.tripready.domain.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 관리자 - 국가 상세 응답 DTO
 * [apiInfo: 읽기 전용(API 수집)] 와 [manualInfo: 작성·수정 가능(직접 입력)] 를 명확히 분리
 */
public record AdminCountryDetailResponse(
        Long id,
        String countryCode,
        ApiManagedCountryInfo apiInfo,
        ManualCountryInfo manualInfo
) {
    public record ApiManagedCountryInfo(
            Integer visaFreeDays,
            String visaSummary,
            String travelAlertLevel,
            String travelAlertRemark,
            String dangMapUrl,
            BigDecimal exchangeKrwPerUnit,
            Integer exchangeBaseUnit,
            String exchangeCurrencyName,
            LocalDateTime exchangeSourceUpdatedAt,
            LocalDateTime exchangeFetchedAt,
            LocalDateTime countryUpdatedAt
    ) {
    }

    public record ManualCountryInfo(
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
            boolean internetRestricted,
            Integer esimDailyPrice,
            String roamingSummary,
            String usimSummary,
            String wifiSummary,
            String telecomTip
    ) {
    }
}
