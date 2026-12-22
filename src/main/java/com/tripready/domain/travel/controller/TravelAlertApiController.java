package com.tripready.domain.travel.controller;

import com.tripready.domain.travel.dto.TravelAlertCardResponse;
import com.tripready.domain.travel.service.TravelAlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

//(조회 테스트용 API)

@RestController
@RequestMapping("/api/travel")
@RequiredArgsConstructor
public class TravelAlertApiController {

    private final TravelAlertService travelAlertService;

    // 테스트 예: GET http://localhost:8080/api/travel/alert?countryCode=JP
    @GetMapping("/alert")
    public ResponseEntity<TravelAlertCardResponse> getTravelAlert(@RequestParam String countryCode) {
        return ResponseEntity.ok(travelAlertService.getTravelAlertInfo(countryCode));
    }
}