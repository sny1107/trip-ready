package com.tripready.domain.exchange.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExchangeScheduler {

    private final ExchangeService exchangeService;

    @Scheduled(fixedDelay = 1000L * 60 * 60 * 3)    //시간 설정 코드
    public void scheduledSync() {
        log.info("[스케줄러] 환율 자동 갱신 시작");
        exchangeService.syncExchangeRates();
    }
}