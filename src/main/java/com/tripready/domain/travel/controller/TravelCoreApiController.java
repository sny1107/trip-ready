package com.tripready.domain.travel.controller;

import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.dto.CountryOptionResponse;
import com.tripready.domain.travel.dto.TravelCoreInfoResponse;
import com.tripready.domain.travel.service.TravelCoreInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 메인 여행 화면용 국가/도시 선택지 및 여행 정보 조회 API
 * (IntelliJ 빌드 시 -parameters 플래그 유무와 무관하게 동작하도록 @RequestParam 이름 명시)
 */
@RestController
@RequestMapping("/api/travel")
@RequiredArgsConstructor
public class TravelCoreApiController {

    private final TravelCoreInfoService travelCoreInfoService;

    // GET http://localhost:8080/api/travel/countries
    @GetMapping("/countries")
    public ResponseEntity<List<CountryOptionResponse>> getCountries() {
        return ResponseEntity.ok(travelCoreInfoService.getAllCountries());
    }

    // GET http://localhost:8080/api/travel/core/cities?countryCode=JP
    @GetMapping("/core/cities")
    public ResponseEntity<List<CityResponse>> getCitiesByCountry(
            @RequestParam("countryCode") String countryCode
    ) {
        return ResponseEntity.ok(travelCoreInfoService.getCitiesByCountry(countryCode));
    }

    // GET http://localhost:8080/api/travel/info?countryCode=JP&cityId=1&stayDays=4
    @GetMapping("/info")
    public ResponseEntity<TravelCoreInfoResponse> getCoreTravelInfo(
            @RequestParam("countryCode") String countryCode,
            @RequestParam("cityId") Long cityId,
            @RequestParam(name = "stayDays", defaultValue = "4") int stayDays
    ) {
        return ResponseEntity.ok(travelCoreInfoService.getCoreTravelInfo(countryCode, cityId, stayDays));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}
