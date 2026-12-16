package com.tripready.domain.exchange.dto;

import com.tripready.domain.exchange.entity.ExchangeRate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExchangeRateResponse(
        String currencyCode,
        String currencyName,
        Integer baseUnit,
        BigDecimal krwPerUnit,
        LocalDateTime sourceUpdatedAt,
        LocalDateTime fetchedAt
) {
    public static ExchangeRateResponse from(ExchangeRate entity) {
        return new ExchangeRateResponse(
                entity.getCurrencyCode(),
                entity.getCurrencyName(),
                entity.getBaseUnit(),
                entity.getKrwPerUnit(),
                entity.getSourceUpdatedAt(),
                entity.getFetchedAt()
        );
    }
}