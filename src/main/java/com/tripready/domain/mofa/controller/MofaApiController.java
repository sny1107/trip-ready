package com.tripready.domain.mofa.controller;

import com.tripready.domain.mofa.service.MofaVisaSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/mofa/visa")
@RequiredArgsConstructor
public class MofaApiController {

    private final MofaVisaSyncService mofaVisaSyncService;

    // 대상 국가 일괄 동기화 (POST http://localhost:8080/api/mofa/visa/sync)
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncAllTargetCountries() {
        int count = mofaVisaSyncService.syncTargetCountries();
        return ResponseEntity.ok(Map.of(
                "message", "외교부 입국허가요건 동기화 완료",
                "syncedCount", count
        ));
    }

    // 브라우저 주소창 테스트용 단건 동기화 (GET http://localhost:8080/api/mofa/visa/sync/JP)
    @GetMapping("/sync/{countryCode}")
    public ResponseEntity<Map<String, Object>> syncSingle(@PathVariable String countryCode) {
        boolean success = mofaVisaSyncService.syncSingleCountry(countryCode);
        return ResponseEntity.ok(Map.of(
                "countryCode", countryCode.toUpperCase(),
                "synced", success
        ));
    }
}