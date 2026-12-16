package com.tripready.domain.exchange.controller;

import com.tripready.domain.exchange.dto.ExchangeRateResponse;
import com.tripready.domain.exchange.service.ExchangeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/exchange")
@RequiredArgsConstructor
public class ExchangeApiController {

    private final ExchangeService exchangeService;

    @GetMapping("/{currencyCode}")
    public ResponseEntity<ExchangeRateResponse> getExchangeRate(@PathVariable String currencyCode) {
        return ResponseEntity.ok(exchangeService.getRateByCurrencyCode(currencyCode));
    }

    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> manualSync() {
        int count = exchangeService.syncExchangeRates();
        return ResponseEntity.ok(Map.of(
                "message", "환율 동기화 완료",
                "updatedCount", count
        ));
    }
}