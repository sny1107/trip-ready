package com.tripready.domain.exchange.service;

import com.tripready.domain.exchange.client.OpenErApiClient;
import com.tripready.domain.exchange.dto.ExchangeRateResponse;
import com.tripready.domain.exchange.dto.OpenErApiResponse;
import com.tripready.domain.exchange.entity.ExchangeRate;
import com.tripready.domain.exchange.repository.ExchangeRateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExchangeService {

    private final OpenErApiClient openErApiClient;
    private final ExchangeRateRepository exchangeRateRepository;

    private record CurrencyMeta(String name, int baseUnit) {}

    private static final Map<String, CurrencyMeta> TARGET_CURRENCIES = Map.ofEntries(
            Map.entry("USD", new CurrencyMeta("미국 달러", 1)),
            Map.entry("JPY", new CurrencyMeta("일본 엔", 100)),
            Map.entry("VND", new CurrencyMeta("베트남 동", 100)),
            Map.entry("THB", new CurrencyMeta("태국 바트", 1)),
            Map.entry("TWD", new CurrencyMeta("대만 달러", 1)),
            Map.entry("HKD", new CurrencyMeta("홍콩 달러", 1)),
            Map.entry("SGD", new CurrencyMeta("싱가포르 달러", 1)),
            Map.entry("PHP", new CurrencyMeta("필리핀 페소", 1)),
            Map.entry("IDR", new CurrencyMeta("인도네시아 루피아", 100)),
            Map.entry("EUR", new CurrencyMeta("유로", 1)),
            Map.entry("GBP", new CurrencyMeta("영국 파운드", 1)),
            Map.entry("AUD", new CurrencyMeta("호주 달러", 1)),
            Map.entry("CNY", new CurrencyMeta("중국 위안", 1)),
            Map.entry("CHF", new CurrencyMeta("스위스 프랑", 1)),
            Map.entry("CAD", new CurrencyMeta("캐나다 달러", 1))
    );

    @Transactional
    public int syncExchangeRates() {
        OpenErApiResponse response;
        try {
            response = openErApiClient.fetchLatestRates();
        } catch (Exception e) {
            log.error("[환율 갱신 실패] 외부 API 호출 오류 - 기존 DB 값을 유지합니다: {}", e.getMessage());
            return 0;
        }

        if (response == null || !response.isSuccess()) {
            log.warn("[환율 갱신 실패] API 응답이 비정상입니다 - 기존 DB 값을 유지합니다.");
            return 0;
        }

        LocalDateTime sourceUpdatedAt = response.timeLastUpdateUnix() != null
                ? LocalDateTime.ofInstant(Instant.ofEpochSecond(response.timeLastUpdateUnix()), ZoneId.of("Asia/Seoul"))
                : LocalDateTime.now();
        LocalDateTime now = LocalDateTime.now();

        int updatedCount = 0;

        for (Map.Entry<String, CurrencyMeta> entry : TARGET_CURRENCIES.entrySet()) {
            String code = entry.getKey();
            CurrencyMeta meta = entry.getValue();
            BigDecimal ratePerKrw = response.rates().get(code);

            if (ratePerKrw == null || ratePerKrw.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal krwPerUnit = BigDecimal.valueOf(meta.baseUnit())
                    .divide(ratePerKrw, 2, RoundingMode.HALF_UP);

            exchangeRateRepository.findById(code).ifPresentOrElse(
                    existing -> existing.updateRate(krwPerUnit, sourceUpdatedAt, now),
                    () -> exchangeRateRepository.save(ExchangeRate.builder()
                            .currencyCode(code)
                            .currencyName(meta.name())
                            .baseUnit(meta.baseUnit())
                            .krwPerUnit(krwPerUnit)
                            .sourceUpdatedAt(sourceUpdatedAt)
                            .fetchedAt(now)
                            .build())
            );
            updatedCount++;
        }

        log.info("[환율 갱신 완료] 총 {}개 통화 저장 (기준 시각: {})", updatedCount, sourceUpdatedAt);
        return updatedCount;
    }

    @Transactional(readOnly = true)
    public ExchangeRateResponse getRateByCurrencyCode(String currencyCode) {
        ExchangeRate rate = exchangeRateRepository.findById(currencyCode.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("지원하지 않거나 아직 캐싱되지 않은 통화입니다: " + currencyCode));
        return ExchangeRateResponse.from(rate);
    }
}