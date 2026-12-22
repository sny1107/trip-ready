package com.tripready.domain.travel.controller;

import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


import java.util.List;

//(방문 국가 → 방문 도시 드롭다운용)
@RestController
@RequestMapping("/api/travel")
@RequiredArgsConstructor
public class TravelApiController {

    private final CityRepository cityRepository;

    // 테스트 예: GET http://localhost:8080/api/travel/cities?countryCode=JP
    @GetMapping("/cities")
    public ResponseEntity<List<CityResponse>> getCitiesByCountry(@RequestParam String countryCode) {
        List<CityResponse> cities = cityRepository
                .findByCountry_CountryCodeIgnoreCaseOrderByIdAsc(countryCode)
                .stream()
                .map(CityResponse::from)
                .toList();

        return ResponseEntity.ok(cities);
    }
}