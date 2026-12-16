package com.tripready.domain.airport.controller;

import com.tripready.domain.airport.dto.AirportRouteResponse;
import com.tripready.domain.airport.service.AirportRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

//(조회 & 수동 동기화 테스트)

@RestController
@RequestMapping("/api/airport")
@RequiredArgsConstructor
public class AirportApiController {

    private final AirportRouteService airportRouteService;

    // 카드 조회 테스트: GET http://localhost:8080/api/airport/routes?cityId=1
    @GetMapping("/routes")
    public ResponseEntity<AirportRouteResponse> getRoutes(@RequestParam Long cityId) {
        return ResponseEntity.ok(airportRouteService.getOperatingRoutesByCity(cityId));
    }

    // 관리자 버튼 연동용: POST http://localhost:8080/api/airport/sync
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncPost() {
        return ResponseEntity.ok(airportRouteService.syncAllAirportRoutes());
    }

    // 브라우저 주소창 테스트용: GET http://localhost:8080/api/airport/sync (배포 전 제거 권장)
    @GetMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncGetForTest() {
        return ResponseEntity.ok(airportRouteService.syncAllAirportRoutes());
    }
}