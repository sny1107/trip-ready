package com.tripready.domain.airport.service;

import com.tripready.domain.airport.client.IncheonAirportClient;
import com.tripready.domain.airport.client.KacAirportClient;
import com.tripready.domain.airport.client.KacAirportClient.RoutePair;
import com.tripready.domain.airport.dto.AirportRouteResponse;
import com.tripready.domain.airport.dto.AirportRouteResponse.RouteItem;
import com.tripready.domain.airport.entity.AirportRoute;
import com.tripready.domain.airport.repository.AirportRouteRepository;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

//(누적 동기화 + 카드 조회)

@Slf4j
@Service
@RequiredArgsConstructor
public class AirportRouteService {

    private final IncheonAirportClient incheonAirportClient;
    private final KacAirportClient kacAirportClient;
    private final CityRepository cityRepository;
    private final AirportRouteRepository airportRouteRepository;

    private static final Map<String, String> KOREAN_AIRPORT_NAMES = Map.of(
            "ICN", "인천",
            "GMP", "김포",
            "PUS", "김해",
            "CJJ", "청주",
            "TAE", "대구",
            "CJU", "제주",
            "MWX", "무안",
            "YNY", "양양"
    );

    // 카드 출력 시 주요 공항 정렬 순서 (인천 → 김포 → 김해 → 청주 → 대구 → 제주)
    private static final Map<String, Integer> AIRPORT_SORT_ORDER = Map.of(
            "ICN", 1,
            "GMP", 2,
            "PUS", 3,
            "CJJ", 4,
            "TAE", 5,
            "CJU", 6,
            "MWX", 7,
            "YNY", 8
    );

    /**
     * 「이용 가능 국제공항 및 비행시간」 카드 조회 (DB-First)
     */
    @Transactional(readOnly = true)
    public AirportRouteResponse getOperatingRoutesByCity(Long cityId) {
        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 도시 ID입니다: " + cityId));

        List<AirportRoute> operatingRoutes = airportRouteRepository.findByCity_IdAndOperatingTrue(cityId)
                .stream()
                .sorted(Comparator.comparingInt(
                        r -> AIRPORT_SORT_ORDER.getOrDefault(r.getDepAirportCode(), 99)
                ))
                .toList();

        List<RouteItem> items = operatingRoutes.stream()
                .map(RouteItem::from)
                .toList();

        LocalDateTime latestConfirmed = operatingRoutes.stream()
                .map(AirportRoute::getLastConfirmedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        String arrivalDisplay = String.format("도착 공항: %s (%s)",
                city.getMainAirportName(),
                city.getMainAirportCode()
        );

        return new AirportRouteResponse(
                city.getId(),
                city.getCityName(),
                city.getMainAirportCode(),
                city.getMainAirportName(),
                arrivalDisplay,
                items,
                latestConfirmed
        );
    }

    /**
     * 인천공항 + 한국공항공사 API 동시 조회 후 우리 DB(cities)에 매칭되는 취항 노선 누적 갱신
     */
    @Transactional
    public Map<String, Object> syncAllAirportRoutes() {
        LocalDateTime now = LocalDateTime.now();
        int icnConfirmed = 0;
        int kacConfirmed = 0;

        // 1. 인천공항(ICN) 출발 노선 확인
        try {
            Set<String> icnDestinations = incheonAirportClient.fetchActiveDestinationCodes();
            for (String arrCode : icnDestinations) {
                if (confirmOrCreateRoute("ICN", arrCode, now)) {
                    icnConfirmed++;
                }
            }
        } catch (Exception e) {
            log.error("[인천공항 노선 동기화 오류 - 기존 DB 유지] {}", e.getMessage());
        }

        // 2. 한국공항공사 지방공항 출발 노선 확인
        try {
            Set<RoutePair> kacPairs = kacAirportClient.fetchActiveInternationalRoutes();
            for (RoutePair pair : kacPairs) {
                if (confirmOrCreateRoute(pair.depAirportCode(), pair.arrAirportCode(), now)) {
                    kacConfirmed++;
                }
            }
        } catch (Exception e) {
            log.error("[한국공항공사 노선 동기화 오류 - 기존 DB 유지] {}", e.getMessage());
        }

        log.info("[공항 노선 누적 동기화 완료] 인천={}건, 지방공항={}건 확인", icnConfirmed, kacConfirmed);
        return Map.of(
                "message", "취항 공항 노선 동기화 완료",
                "incheonConfirmedCount", icnConfirmed,
                "kacConfirmedCount", kacConfirmed,
                "syncedAt", now
        );
    }

    /**
     * 1) 이미 시드된 (출발공항, 도착공항) 노선이 있으면 즉시 운항 확인(보조 공항 HND·DMK 등도 자동 매칭)
     * 2) 시드되지 않았더라도 cities.main_airport_code와 일치하면 신규 취항 노선으로 자동 추가
     */
    private boolean confirmOrCreateRoute(String depCode, String arrCode, LocalDateTime confirmedAt) {
        Optional<AirportRoute> existingRoute =
                airportRouteRepository.findByDepAirportCodeIgnoreCaseAndArrAirportCodeIgnoreCase(depCode, arrCode);

        if (existingRoute.isPresent()) {
            existingRoute.get().markOperating(confirmedAt);
            return true;
        }

        Optional<City> matchedCity = cityRepository.findByMainAirportCodeIgnoreCase(arrCode);
        if (matchedCity.isEmpty()) {
            return false;
        }

        City city = matchedCity.get();
        String depName = KOREAN_AIRPORT_NAMES.getOrDefault(depCode, depCode);

        airportRouteRepository.save(AirportRoute.builder()
                .city(city)
                .depAirportCode(depCode)
                .depAirportName(depName)
                .arrAirportCode(arrCode)
                .direct(true)
                .avgFlightMinutes(null)
                .operating(true)
                .lastConfirmedAt(confirmedAt)
                .build());

        return true;
    }
}