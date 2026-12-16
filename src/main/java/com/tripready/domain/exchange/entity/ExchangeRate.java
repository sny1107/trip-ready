package com.tripready.domain.exchange.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "exchange_rates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class ExchangeRate {

    @Id
    @Column(name = "currency_code", length = 10)
    private String currencyCode;

    @Column(name = "currency_name", nullable = false, length = 50)
    private String currencyName;

    @Column(name = "base_unit", nullable = false)
    private Integer baseUnit;

    @Column(name = "krw_per_unit", nullable = false, precision = 12, scale = 2)
    private BigDecimal krwPerUnit;

    @Column(name = "source_updated_at")
    private LocalDateTime sourceUpdatedAt;

    @Column(name = "fetched_at", nullable = false)
    private LocalDateTime fetchedAt;

    public void updateRate(BigDecimal krwPerUnit, LocalDateTime sourceUpdatedAt, LocalDateTime fetchedAt) {
        this.krwPerUnit = krwPerUnit;
        this.sourceUpdatedAt = sourceUpdatedAt;
        this.fetchedAt = fetchedAt;
    }
}