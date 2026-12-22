package com.tripready.domain.admin.controller;

import com.tripready.domain.admin.dto.AdminCityCreateRequest;
import com.tripready.domain.admin.dto.AdminCityDetailResponse;
import com.tripready.domain.admin.dto.AdminCityUpdateRequest;
import com.tripready.domain.admin.dto.AdminCountryCreateRequest;
import com.tripready.domain.admin.dto.AdminCountryDetailResponse;
import com.tripready.domain.admin.dto.AdminCountryUpdateRequest;
import com.tripready.domain.admin.service.AdminTravelFacadeService;
import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.dto.CountryOptionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 관리자 전용 국가·지역 추가 및 조회·수정 REST API (/api/admin/travel/**)
 * SecurityConfig에 의해 ROLE_ADMIN 권한만 호출 가능
 */
@RestController
@RequestMapping("/api/admin/travel")
@RequiredArgsConstructor
public class AdminTravelApiController {

    private final AdminTravelFacadeService adminTravelFacadeService;

    @GetMapping("/countries")
    public ResponseEntity<List<CountryOptionResponse>> getCountries() {
        return ResponseEntity.ok(adminTravelFacadeService.getAllCountries());
    }

    @GetMapping("/countries/{countryCode}")
    public ResponseEntity<AdminCountryDetailResponse> getCountryDetail(
            @PathVariable("countryCode") String countryCode
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.getCountryDetail(countryCode));
    }

    @PostMapping("/countries")
    public ResponseEntity<Map<String, Object>> createCountry(
            @RequestBody AdminCountryCreateRequest request
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.createCountryAndSync(request));
    }

    @PutMapping("/countries/{countryCode}")
    public ResponseEntity<Map<String, Object>> updateCountry(
            @PathVariable("countryCode") String countryCode,
            @RequestBody AdminCountryUpdateRequest request
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.updateCountryManual(countryCode, request));
    }

    @PostMapping("/countries/{countryCode}/sync")
    public ResponseEntity<Map<String, Object>> resyncCountryApis(
            @PathVariable("countryCode") String countryCode,
            @RequestParam(name = "currencyName", required = false) String currencyName,
            @RequestParam(name = "baseUnit", required = false) Integer baseUnit
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.resyncCountryApis(countryCode, currencyName, baseUnit));
    }

    @GetMapping("/cities")
    public ResponseEntity<List<CityResponse>> getCities(
            @RequestParam("countryCode") String countryCode
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.getCitiesByCountry(countryCode));
    }

    @GetMapping("/cities/{cityId}")
    public ResponseEntity<AdminCityDetailResponse> getCityDetail(
            @PathVariable("cityId") Long cityId
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.getCityDetail(cityId));
    }

    @PostMapping("/cities")
    public ResponseEntity<Map<String, Object>> createCity(
            @RequestBody AdminCityCreateRequest request
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.createCityAndSync(request));
    }

    @PutMapping("/cities/{cityId}")
    public ResponseEntity<Map<String, Object>> updateCity(
            @PathVariable("cityId") Long cityId,
            @RequestBody AdminCityUpdateRequest request
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.updateCityManual(cityId, request));
    }

    @PostMapping("/cities/{cityId}/sync-routes")
    public ResponseEntity<Map<String, Object>> resyncCityRoutes(
            @PathVariable("cityId") Long cityId
    ) {
        return ResponseEntity.ok(adminTravelFacadeService.resyncCityAirportRoutes(cityId));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}
