package com.tripready.domain.mofa.controller;

import com.tripready.domain.mofa.service.MofaAlarmSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/mofa/alarm")
@RequiredArgsConstructor
public class MofaAlarmApiController {

    private final MofaAlarmSyncService mofaAlarmSyncService;

    // 17개국 일괄 동기화 (POST http://localhost:8080/api/mofa/alarm/sync)
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncAllTargetCountries() {
        int count = mofaAlarmSyncService.syncTargetCountries();
        return ResponseEntity.ok(Map.of(
                "message", "외교부 여행경보 동기화 완료",
                "syncedCount", count
        ));
    }

    // 브라우저 주소창 단건 테스트용 (GET http://localhost:8080/api/mofa/alarm/sync/JP)
    @GetMapping("/sync/{countryCode}")
    public ResponseEntity<Map<String, Object>> syncSingle(@PathVariable String countryCode) {
        boolean success = mofaAlarmSyncService.syncSingleCountry(countryCode);
        return ResponseEntity.ok(Map.of(
                "countryCode", countryCode.toUpperCase(),
                "synced", success
        ));
    }
}