package com.tripready.domain.travel.controller;

import com.tripready.domain.travel.dto.VisaEntryCardResponse;
import com.tripready.domain.travel.service.VisaEntryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

//조회 테스트용 api
@RestController
@RequestMapping("/api/travel")
@RequiredArgsConstructor
public class VisaEntryApiController {

    private final VisaEntryService visaEntryService;

    // 테스트 예: GET http://localhost:8080/api/travel/visa?countryCode=JP&stayDays=4
    @GetMapping("/visa")
    public ResponseEntity<VisaEntryCardResponse> getVisaEntryInfo(
            @RequestParam String countryCode,
            @RequestParam(defaultValue = "4") int stayDays
    ) {
        return ResponseEntity.ok(visaEntryService.getVisaAndEntryInfo(countryCode, stayDays));
    }
}