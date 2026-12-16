package com.tripready.domain.mofa.service;

import com.tripready.domain.mofa.client.MofaAlarmClient;
import com.tripready.domain.mofa.dto.MofaAlarmApiResponse;
import com.tripready.domain.mofa.dto.MofaAlarmApiResponse.AlarmItem;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

//(경보 단계 변환 및 DB 동기화)

@Slf4j
@Service
@RequiredArgsConstructor
public class MofaAlarmSyncService {

    private final MofaAlarmClient mofaAlarmClient;
    private final CountryRepository countryRepository;

    // 입국허가요건과 동일한 대상 국가 17개국
    private static final Set<String> TARGET_COUNTRY_CODES = Set.of(
            "JP", "VN", "TH", "TW", "HK", "SG", "PH", "ID",
            "US", "GB", "FR", "IT", "ES", "CH", "AU", "CN", "CA"
    );

    /**
     * 대상 17개국의 여행경보를 일괄 조회해 countries 테이블에 반영
     */
    @Transactional
    public int syncTargetCountries() {
        MofaAlarmApiResponse response = mofaAlarmClient.fetchAllAlarms();
        if (response == null || !response.isSuccess()) {
            log.warn("[외교부 여행경보 동기화 실패] API 응답이 정상이 아닙니다.");
            return 0;
        }

        // 국가 코드별로 가장 높은 경보 단계 항목을 대표로 선별
        Map<String, AlarmItem> highestByCountry = new HashMap<>();
        for (AlarmItem item : response.extractItems()) {
            if (item.countryIsoAlp2() == null) {
                continue;
            }
            String isoCode = item.countryIsoAlp2().trim().toUpperCase();
            if (!TARGET_COUNTRY_CODES.contains(isoCode)) {
                continue;
            }

            highestByCountry.merge(isoCode, item, (prev, curr) ->
                    parseLevelRank(curr.alarmLvl()) >= parseLevelRank(prev.alarmLvl()) ? curr : prev
            );
        }

        int syncedCount = 0;
        for (String isoCode : TARGET_COUNTRY_CODES) {
            AlarmItem item = highestByCountry.get(isoCode);
            if (item != null) {
                upsertAlarm(isoCode, item);
                syncedCount++;
            } else {
                // 경보 목록에 없는 국가는 '경보 없음 (전 지역 안전)'으로 갱신
                countryRepository.findByCountryCodeIgnoreCase(isoCode).ifPresent(existing ->
                        existing.updateTravelAlert(null, null, "경보 없음", "전 지역 안전", null)
                );
                syncedCount++;
            }
        }

        log.info("[외교부 여행경보 동기화 완료] 총 {}개국 반영", syncedCount);
        return syncedCount;
    }

    /**
     * 특정 국가 1건만 테스트 동기화 (예: JP, PH, GH)
     */
    @Transactional
    public boolean syncSingleCountry(String countryIsoCode) {
        String isoCode = countryIsoCode.trim().toUpperCase();
        MofaAlarmApiResponse response = mofaAlarmClient.fetchByCountryIso(isoCode);
        if (response == null || !response.isSuccess()) {
            return false;
        }

        List<AlarmItem> items = response.extractItems();
        if (items.isEmpty()) {
            // API에 발령된 경보 데이터가 없는 경우 -> 안전 지역 처리
            countryRepository.findByCountryCodeIgnoreCase(isoCode).ifPresent(existing ->
                    existing.updateTravelAlert(null, null, "경보 없음", "전 지역 안전", null)
            );
            return true;
        }

        AlarmItem selected = items.stream()
                .reduce((a, b) -> parseLevelRank(b.alarmLvl()) >= parseLevelRank(a.alarmLvl()) ? b : a)
                .orElse(items.get(0));

        upsertAlarm(isoCode, selected);
        return true;
    }

    private void upsertAlarm(String isoCode, AlarmItem item) {
        String levelText = formatAlarmLevel(item.alarmLvl());
        String remarkText = buildAlarmRemark(levelText, item.regionTy(), item.remark());

        countryRepository.findByCountryCodeIgnoreCase(isoCode).ifPresentOrElse(
                existing -> existing.updateTravelAlert(
                        item.countryNm(),
                        item.countryEngNm(),
                        levelText,
                        remarkText,
                        item.dangMapDownloadUrl()
                ),
                () -> countryRepository.save(Country.builder()
                        .countryCode(isoCode)
                        .countryName(item.countryNm())
                        .countryEngName(item.countryEngNm())
                        .travelAlertLevel(levelText)
                        .travelAlertRemark(remarkText)
                        .dangMapUrl(item.dangMapDownloadUrl())
                        .passportValidityMonths(6)
                        .updatedAt(LocalDateTime.now())
                        .build())
        );
    }

    private int parseLevelRank(String alarmLvl) {
        if (alarmLvl == null || alarmLvl.isBlank()) {
            return 0;
        }
        String trimmed = alarmLvl.trim();
        return switch (trimmed) {
            case "1" -> 1;
            case "2" -> 2;
            case "3" -> 3;
            case "4" -> 4;
            default -> 2; // 특별여행주의보 등 텍스트 코드 대비
        };
    }

    private String formatAlarmLevel(String alarmLvl) {
        if (alarmLvl == null || alarmLvl.isBlank()) {
            return "경보 없음";
        }
        return switch (alarmLvl.trim()) {
            case "1" -> "1단계 (여행유의)";
            case "2" -> "2단계 (여행자제)";
            case "3" -> "3단계 (출국권고)";
            case "4" -> "4단계 (여행금지)";
            default -> alarmLvl.trim();
        };
    }

    private String buildAlarmRemark(String levelText, String regionTy, String remark) {
        if ("경보 없음".equals(levelText)) {
            return "전 지역 안전";
        }
        boolean hasRegion = regionTy != null && !regionTy.isBlank();
        boolean hasRemark = remark != null && !remark.isBlank();

        if (hasRegion && hasRemark) {
            if (remark.trim().contains(regionTy.trim())) {
                return remark.trim();
            }
            return regionTy.trim() + " (" + remark.trim() + ")";
        }
        if (hasRemark) {
            return remark.trim();
        }
        if (hasRegion) {
            return regionTy.trim() + " 지역";
        }
        return "상세 경보 지역 확인 필요";
    }
}