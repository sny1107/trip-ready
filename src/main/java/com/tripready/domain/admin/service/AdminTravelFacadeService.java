package com.tripready.domain.admin.service;

import com.tripready.domain.admin.dto.AdminCityCreateRequest;
import com.tripready.domain.admin.dto.AdminCityDetailResponse;
import com.tripready.domain.admin.dto.AdminCityUpdateRequest;
import com.tripready.domain.admin.dto.AdminCountryCreateRequest;
import com.tripready.domain.admin.dto.AdminCountryDetailResponse;
import com.tripready.domain.admin.dto.AdminCountryUpdateRequest;
import com.tripready.domain.airport.service.AirportRouteService;
import com.tripready.domain.exchange.client.OpenErApiClient;
import com.tripready.domain.exchange.dto.OpenErApiResponse;
import com.tripready.domain.mofa.service.MofaAlarmSyncService;
import com.tripready.domain.mofa.service.MofaVisaSyncService;
import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.dto.CountryOptionResponse;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.entity.Country;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 관리자 여행지 관리 파사드 서비스
 * - DB 트랜잭션 커밋 후 외부 API(외교부 비자·여행경보·환율·공항) 동기화를 안전하게 호출
 * - 기존 mofa / exchange / airport 도메인 파일을 수정하지 않고 조합하여 병합 충돌 방지
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminTravelFacadeService {

    private final AdminTravelPersistenceService persistenceService;
    private final MofaVisaSyncService mofaVisaSyncService;
    private final MofaAlarmSyncService mofaAlarmSyncService;
    private final OpenErApiClient openErApiClient;
    private final AirportRouteService airportRouteService;

    public List<CountryOptionResponse> getAllCountries() {
        return persistenceService.getAllCountries();
    }

    public List<CityResponse> getCitiesByCountry(String countryCode) {
        return persistenceService.getCitiesByCountry(countryCode);
    }

    public AdminCountryDetailResponse getCountryDetail(String countryCode) {
        return persistenceService.getCountryDetail(countryCode);
    }

    public AdminCityDetailResponse getCityDetail(Long cityId) {
        return persistenceService.getCityDetail(cityId);
    }

    /**
     * 신규 국가 저장 후 외교부 비자·외교부 여행경보·환율 API 즉시 동기화
     */
    public Map<String, Object> createCountryAndSync(AdminCountryCreateRequest req) {
        Country saved = persistenceService.saveNewCountry(req);
        Map<String, Boolean> syncResult = syncCountryExternalApis(
                saved.getCountryCode(),
                saved.getCurrencyCode(),
                req.currencyName(),
                req.currencyBaseUnit()
        );

        AdminCountryDetailResponse detail = persistenceService.getCountryDetail(saved.getCountryCode());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "신규 서비스 국가가 등록되었습니다.");
        result.put("syncResult", syncResult);
        result.put("country", detail);
        return result;
    }

    /**
     * 기존 국가의 직접 입력 항목만 수정 (API 필드는 그대로 보호)
     */
    public Map<String, Object> updateCountryManual(String countryCode, AdminCountryUpdateRequest req) {
        Country updated = persistenceService.updateCountryManualFields(countryCode, req);
        AdminCountryDetailResponse detail = persistenceService.getCountryDetail(updated.getCountryCode());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "국가 직접 관리 정보가 수정되었습니다.");
        result.put("country", detail);
        return result;
    }

    /**
     * 특정 국가의 API 전용 항목(외교부 비자·여행경보·환율) 재동기화
     */
    public Map<String, Object> resyncCountryApis(String countryCode, String currencyName, Integer baseUnit) {
        AdminCountryDetailResponse before = persistenceService.getCountryDetail(countryCode);
        String resolvedCurrencyName = (currencyName != null && !currencyName.isBlank())
                ? currencyName
                : before.manualInfo().currencyName();
        Integer resolvedBaseUnit = (baseUnit != null)
                ? baseUnit
                : before.manualInfo().currencyBaseUnit();

        Map<String, Boolean> syncResult = syncCountryExternalApis(
                before.countryCode(),
                before.manualInfo().currencyCode(),
                resolvedCurrencyName,
                resolvedBaseUnit
        );

        AdminCountryDetailResponse refreshed = persistenceService.getCountryDetail(before.countryCode());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "외부 API(비자·여행경보·환율) 재동기화를 완료했습니다.");
        result.put("syncResult", syncResult);
        result.put("country", refreshed);
        return result;
    }

    /**
     * 신규 도시(지역) 저장 후 공항 취항 노선 API 즉시 동기화
     */
    public Map<String, Object> createCityAndSync(AdminCityCreateRequest req) {
        City saved = persistenceService.saveNewCity(req);
        boolean airportSynced = trySyncAirportRoutes();

        AdminCityDetailResponse detail = persistenceService.getCityDetail(saved.getId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "신규 서비스 지역(도시)이 등록되었습니다.");
        result.put("airportSynced", airportSynced);
        result.put("city", detail);
        return result;
    }

    /**
     * 기존 도시(지역) 직접 관리 정보 및 노선 평균 비행시간(분) 수정
     */
    public Map<String, Object> updateCityManual(Long cityId, AdminCityUpdateRequest req) {
        City updated = persistenceService.updateCityManualFields(cityId, req);
        AdminCityDetailResponse detail = persistenceService.getCityDetail(updated.getId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "지역(도시) 및 평균 비행시간 정보가 수정되었습니다.");
        result.put("city", detail);
        return result;
    }

    /**
     * 공항 취항 노선 API 재동기화 후 도시 상세 반환
     */
    public Map<String, Object> resyncCityAirportRoutes(Long cityId) {
        persistenceService.getCityDetail(cityId); // 존재 검증
        boolean airportSynced = trySyncAirportRoutes();
        AdminCityDetailResponse detail = persistenceService.getCityDetail(cityId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "공항 취항 노선 API 재동기화를 완료했습니다.");
        result.put("airportSynced", airportSynced);
        result.put("city", detail);
        return result;
    }

    private Map<String, Boolean> syncCountryExternalApis(String countryCode,
                                                         String currencyCode,
                                                         String currencyName,
                                                         Integer baseUnit) {
        boolean visaSynced = false;
        boolean alarmSynced = false;
        boolean exchangeSynced = false;

        try {
            visaSynced = mofaVisaSyncService.syncSingleCountry(countryCode);
        } catch (Exception e) {
            log.warn("[관리자 비자 동기화 실패] countryCode={}, msg={}", countryCode, e.getMessage());
        }

        try {
            alarmSynced = mofaAlarmSyncService.syncSingleCountry(countryCode);
        } catch (Exception e) {
            log.warn("[관리자 여행경보 동기화 실패] countryCode={}, msg={}", countryCode, e.getMessage());
        }

        if (currencyCode != null && !currencyCode.isBlank()) {
            exchangeSynced = trySyncSingleCurrency(currencyCode, currencyName, baseUnit);
        }

        Map<String, Boolean> status = new LinkedHashMap<>();
        status.put("visaSynced", visaSynced);
        status.put("alarmSynced", alarmSynced);
        status.put("exchangeSynced", exchangeSynced);
        return status;
    }

    private boolean trySyncSingleCurrency(String currencyCode, String currencyName, Integer baseUnit) {
        try {
            OpenErApiResponse response = openErApiClient.fetchLatestRates();
            if (response == null || !response.isSuccess()) {
                return false;
            }
            String code = currencyCode.trim().toUpperCase(Locale.ROOT);
            BigDecimal ratePerKrw = response.rates().get(code);
            if (ratePerKrw == null || ratePerKrw.compareTo(BigDecimal.ZERO) <= 0) {
                return false;
            }

            int unit = (baseUnit != null && baseUnit == 100) ? 100 : 1;
            BigDecimal krwPerUnit = BigDecimal.valueOf(unit)
                    .divide(ratePerKrw, 2, RoundingMode.HALF_UP);

            LocalDateTime sourceUpdatedAt = response.timeLastUpdateUnix() != null
                    ? LocalDateTime.ofInstant(Instant.ofEpochSecond(response.timeLastUpdateUnix()), ZoneId.of("Asia/Seoul"))
                    : LocalDateTime.now();

            persistenceService.upsertSingleCurrencyRate(code, currencyName, unit, krwPerUnit, sourceUpdatedAt);
            return true;
        } catch (Exception e) {
            log.warn("[관리자 환율 단건 동기화 실패] currencyCode={}, msg={}", currencyCode, e.getMessage());
            return false;
        }
    }

    private boolean trySyncAirportRoutes() {
        try {
            airportRouteService.syncAllAirportRoutes();
            return true;
        } catch (Exception e) {
            log.warn("[관리자 공항 노선 동기화 실패] msg={}", e.getMessage());
            return false;
        }
    }
}
