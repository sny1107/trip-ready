package com.tripready.domain.travel.dto;

import com.tripready.domain.travel.entity.Country;

/**
 * 방문 국가 드롭다운 옵션 응답 DTO
 */
public record CountryOptionResponse(
        Long id,
        String countryCode,
        String countryName,
        String countryEngName,
        String currencyCode
) {
    public static CountryOptionResponse from(Country country) {
        return new CountryOptionResponse(
                country.getId(),
                country.getCountryCode(),
                country.getCountryName(),
                country.getCountryEngName(),
                country.getCurrencyCode()
        );
    }
}

