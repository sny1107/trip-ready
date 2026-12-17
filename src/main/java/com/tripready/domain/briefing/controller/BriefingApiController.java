package com.tripready.domain.briefing.controller;

import com.tripready.domain.briefing.dto.BriefingResponse;
import com.tripready.domain.briefing.service.BriefingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/briefing")
@RequiredArgsConstructor
public class BriefingApiController {

    private final BriefingService briefingService;

    // 테스트 예: GET http://localhost:8080/api/briefing?cityId=1&days=4
    @GetMapping
    public ResponseEntity<BriefingResponse> getBriefing(
            @RequestParam Long cityId,
            @RequestParam(defaultValue = "4") int days) {
        return ResponseEntity.ok(briefingService.getBriefing(cityId, days));
    }
}