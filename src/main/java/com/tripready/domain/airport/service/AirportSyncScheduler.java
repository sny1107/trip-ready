package com.tripready.domain.airport.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AirportSyncScheduler {

    private final AirportRouteService airportRouteService;

    // 매일 오전 06:30 자동 실행 (서버 시작 시 무분별한 호출 방지)
    @Scheduled(cron = "0 30 6 * * *", zone = "Asia/Seoul")
    public void scheduledAirportSync() {
        log.info("[스케줄러] 인천·한국공항공사 취항 노선 누적 동기화 시작");
        airportRouteService.syncAllAirportRoutes();
    }
}