package com.tripready.domain.admin.service;

import com.tripready.domain.admin.dto.AdminCityCreateRequest;
import com.tripready.domain.admin.dto.AdminCityCreateRequest.RouteFlightTimeInput;
import com.tripready.domain.admin.dto.AdminCityDetailResponse;
import com.tripready.domain.admin.dto.AdminCityDetailResponse.ManualCityInfo;
import com.tripready.domain.admin.dto.AdminCityDetailResponse.RouteManageItem;
import com.tripready.domain.admin.dto.AdminCityUpdateRequest;
import com.tripready.domain.admin.dto.AdminCountryCreateRequest;
import com.tripready.domain.admin.dto.AdminCountryDetailResponse;
import com.tripready.domain.admin.dto.AdminCountryDetailResponse.ApiManagedCountryInfo;
import com.tripready.domain.admin.dto.AdminCountryDetailResponse.ManualCountryInfo;
import com.tripready.domain.admin.dto.AdminCountryUpdateRequest;
import com.tripready.domain.airport.entity.AirportRoute;
import com.tripready.domain.airport.repository.AirportRouteRepository;
import com.tripready.domain.exchange.entity.ExchangeRate;
import com.tripready.domain.exchange.repository.ExchangeRateRepository;
import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.dto.CountryOptionResponse;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CityRepository;
import com.tripready.domain.travel.repository.CountryRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 관리자 국가·도시·노선 DB 저장 및 조회 전담 서비스
 * - 기존 엔티티(Country, City, AirportRoute) 파일을 수정하지 않고 병합 충돌 없이 동작
 * - API 자동 수집 필드는 수정 시 절대 덮어쓰지 않고 기존 DB 값을 보존
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminTravelPersistenceService {

    private static final Map<String, String> KOREAN_DEPARTURE_AIRPORTS = buildDepartureAirportMap();

    private final CountryRepository countryRepository;
    private final CityRepository cityRepository;
    private final AirportRouteRepository airportRouteRepository;
    private final ExchangeRateRepository exchangeRateRepository;
    private final EntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    private static Map<String, String> buildDepartureAirportMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("ICN", "인천");
        map.put("GMP", "김포");
        map.put("PUS", "김해");
        map.put("CJJ", "청주");
        map.put("TAE", "대구");
        map.put("CJU", "제주");
        return map;
    }

    @Transactional(readOnly = true)
    public List<CountryOptionResponse> getAllCountries() {
        return countryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(CountryOptionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CityResponse> getCitiesByCountry(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return List.of();
        }
        return cityRepository.findByCountry_CountryCodeIgnoreCaseOrderByIdAsc(countryCode.trim())
                .stream()
                .map(CityResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminCountryDetailResponse getCountryDetail(String countryCode) {
        Country country = findCountryOrThrow(countryCode);

        ExchangeRate rate = null;
        if (country.getCurrencyCode() != null && !country.getCurrencyCode().isBlank()) {
            rate = exchangeRateRepository.findById(country.getCurrencyCode().trim().toUpperCase(Locale.ROOT))
                    .orElse(null);
        }

        TelecomRow telecom = findTelecomRow(country.getId());

        ApiManagedCountryInfo apiInfo = new ApiManagedCountryInfo(
                country.getVisaFreeDays(),
                sanitizeApiText(country.getVisaSummary()),
                country.getTravelAlertLevel(),
                sanitizeApiText(country.getTravelAlertRemark()),
                country.getDangMapUrl(),
                rate != null ? rate.getKrwPerUnit() : null,
                rate != null ? rate.getBaseUnit() : null,
                rate != null ? rate.getCurrencyName() : null,
                rate != null ? rate.getSourceUpdatedAt() : null,
                rate != null ? rate.getFetchedAt() : null,
                country.getUpdatedAt()
        );

        ManualCountryInfo manualInfo = new ManualCountryInfo(
                country.getCountryName(),
                country.getCountryEngName(),
                country.getCurrencyCode(),
                rate != null ? rate.getCurrencyName() : "",
                rate != null ? rate.getBaseUnit() : 1,
                country.getEntryRequirements(),
                country.getPassportValidityMonths() != null ? country.getPassportValidityMonths() : 6,
                country.getEmbassyContact(),
                country.getLanguage(),
                country.getTimeDiffHours(),
                country.getVoltage(),
                telecom.internetRestricted(),
                telecom.esimDailyPrice(),
                telecom.roamingSummary(),
                telecom.usimSummary(),
                telecom.wifiSummary(),
                telecom.telecomTip()
        );

        return new AdminCountryDetailResponse(
                country.getId(),
                country.getCountryCode(),
                apiInfo,
                manualInfo
        );
    }

    @Transactional
    public Country saveNewCountry(AdminCountryCreateRequest req) {
        String code = normalizeCode(req.countryCode(), 2, "국가 코드(ISO 2자리, 예: MY)");
        String name = requireText(req.countryName(), "한글 국가명을 입력해 주세요.");

        if (countryRepository.findByCountryCodeIgnoreCase(code).isPresent()) {
            throw new IllegalArgumentException("이미 등록된 국가 코드입니다: " + code);
        }

        String currencyCode = cleanOptionalCode(req.currencyCode(), 3, "통화 코드(3자리, 예: MYR)");
        int passportMonths = (req.passportValidityMonths() != null && req.passportValidityMonths() > 0)
                ? req.passportValidityMonths()
                : 6;

        Country saved = countryRepository.save(Country.builder()
                .countryCode(code)
                .countryName(name)
                .countryEngName(cleanNullable(req.countryEngName()))
                .currencyCode(currencyCode)
                .entryRequirements(cleanNullable(req.entryRequirements()))
                .passportValidityMonths(passportMonths)
                .embassyContact(cleanNullable(req.embassyContact()))
                .language(cleanNullable(req.language()))
                .timeDiffHours(req.timeDiffHours())
                .voltage(cleanNullable(req.voltage()))
                .updatedAt(LocalDateTime.now())
                .build());

        upsertTelecomRow(
                saved.getId(),
                Boolean.TRUE.equals(req.internetRestricted()),
                req.esimDailyPrice(),
                req.roamingSummary(),
                req.usimSummary(),
                req.wifiSummary(),
                req.telecomTip()
        );

        return saved;
    }

    @Transactional
    public Country updateCountryManualFields(String countryCode, AdminCountryUpdateRequest req) {
        Country existing = findCountryOrThrow(countryCode);
        String name = requireText(req.countryName(), "한글 국가명을 입력해 주세요.");
        String currencyCode = cleanOptionalCode(req.currencyCode(), 3, "통화 코드(3자리, 예: MYR)");
        int passportMonths = (req.passportValidityMonths() != null && req.passportValidityMonths() > 0)
                ? req.passportValidityMonths()
                : 6;

        // API 수집 필드(visaFreeDays, visaSummary, travelAlertLevel, travelAlertRemark, dangMapUrl)는 기존 값 그대로 유지
        Country merged = Country.builder()
                .id(existing.getId())
                .countryCode(existing.getCountryCode())
                .countryName(name)
                .countryEngName(cleanNullable(req.countryEngName()))
                .currencyCode(currencyCode)
                .visaFreeDays(existing.getVisaFreeDays())
                .visaSummary(existing.getVisaSummary())
                .entryRequirements(cleanNullable(req.entryRequirements()))
                .passportValidityMonths(passportMonths)
                .travelAlertLevel(existing.getTravelAlertLevel())
                .travelAlertRemark(existing.getTravelAlertRemark())
                .dangMapUrl(existing.getDangMapUrl())
                .embassyContact(cleanNullable(req.embassyContact()))
                .language(cleanNullable(req.language()))
                .timeDiffHours(req.timeDiffHours())
                .voltage(cleanNullable(req.voltage()))
                .updatedAt(LocalDateTime.now())
                .build();

        Country saved = countryRepository.save(merged);

        // 통화명이나 기준단위만 수정한 경우 기존 환율 시세(krwPerUnit)는 유지한 채 메타만 반영
        if (currencyCode != null) {
            exchangeRateRepository.findById(currencyCode).ifPresent(existingRate -> {
                String updatedCurrencyName = (req.currencyName() != null && !req.currencyName().isBlank())
                        ? req.currencyName().trim()
                        : existingRate.getCurrencyName();
                int updatedBaseUnit = normalizeBaseUnit(req.currencyBaseUnit(), existingRate.getBaseUnit());
                exchangeRateRepository.save(ExchangeRate.builder()
                        .currencyCode(existingRate.getCurrencyCode())
                        .currencyName(updatedCurrencyName)
                        .baseUnit(updatedBaseUnit)
                        .krwPerUnit(existingRate.getKrwPerUnit())
                        .sourceUpdatedAt(existingRate.getSourceUpdatedAt())
                        .fetchedAt(existingRate.getFetchedAt())
                        .build());
            });
        }

        upsertTelecomRow(
                saved.getId(),
                Boolean.TRUE.equals(req.internetRestricted()),
                req.esimDailyPrice(),
                req.roamingSummary(),
                req.usimSummary(),
                req.wifiSummary(),
                req.telecomTip()
        );

        return saved;
    }

    @Transactional
    public void upsertSingleCurrencyRate(String currencyCode,
                                         String currencyName,
                                         Integer baseUnit,
                                         BigDecimal krwPerUnit,
                                         LocalDateTime sourceUpdatedAt) {
        String code = currencyCode.trim().toUpperCase(Locale.ROOT);
        int unit = normalizeBaseUnit(baseUnit, 1);
        LocalDateTime now = LocalDateTime.now();

        exchangeRateRepository.findById(code).ifPresentOrElse(
                existing -> {
                    String finalName = (currencyName != null && !currencyName.isBlank())
                            ? currencyName.trim()
                            : existing.getCurrencyName();
                    exchangeRateRepository.save(ExchangeRate.builder()
                            .currencyCode(code)
                            .currencyName(finalName)
                            .baseUnit(unit)
                            .krwPerUnit(krwPerUnit)
                            .sourceUpdatedAt(sourceUpdatedAt)
                            .fetchedAt(now)
                            .build());
                },
                () -> {
                    String finalName = (currencyName != null && !currencyName.isBlank())
                            ? currencyName.trim()
                            : code;
                    exchangeRateRepository.save(ExchangeRate.builder()
                            .currencyCode(code)
                            .currencyName(finalName)
                            .baseUnit(unit)
                            .krwPerUnit(krwPerUnit)
                            .sourceUpdatedAt(sourceUpdatedAt)
                            .fetchedAt(now)
                            .build());
                }
        );
    }

    @Transactional(readOnly = true)
    public AdminCityDetailResponse getCityDetail(Long cityId) {
        City city = findCityOrThrow(cityId);
        Country country = city.getCountry();

        List<AirportRoute> existingRoutes = entityManager.createQuery(
                        "SELECT r FROM AirportRoute r WHERE r.city.id = :cityId ORDER BY r.id ASC",
                        AirportRoute.class
                )
                .setParameter("cityId", city.getId())
                .getResultList();

        Map<String, AirportRoute> mainAirportRoutesByDep = new LinkedHashMap<>();
        List<AirportRoute> extraRoutes = new ArrayList<>();

        for (AirportRoute r : existingRoutes) {
            String dep = r.getDepAirportCode().toUpperCase(Locale.ROOT);
            if (r.getArrAirportCode().equalsIgnoreCase(city.getMainAirportCode())
                    && KOREAN_DEPARTURE_AIRPORTS.containsKey(dep)
                    && !mainAirportRoutesByDep.containsKey(dep)) {
                mainAirportRoutesByDep.put(dep, r);
            } else {
                extraRoutes.add(r);
            }
        }

        List<RouteManageItem> routeItems = new ArrayList<>();
        for (Map.Entry<String, String> entry : KOREAN_DEPARTURE_AIRPORTS.entrySet()) {
            String depCode = entry.getKey();
            String depName = entry.getValue();
            AirportRoute matched = mainAirportRoutesByDep.get(depCode);
            if (matched != null) {
                routeItems.add(new RouteManageItem(
                        matched.getId(),
                        matched.getDepAirportCode(),
                        matched.getDepAirportName(),
                        matched.getArrAirportCode(),
                        matched.isOperating(),
                        matched.getLastConfirmedAt(),
                        matched.getAvgFlightMinutes()
                ));
            } else {
                routeItems.add(new RouteManageItem(
                        null,
                        depCode,
                        depName,
                        city.getMainAirportCode(),
                        false,
                        null,
                        null
                ));
            }
        }

        for (AirportRoute extra : extraRoutes) {
            routeItems.add(new RouteManageItem(
                    extra.getId(),
                    extra.getDepAirportCode(),
                    extra.getDepAirportName(),
                    extra.getArrAirportCode(),
                    extra.isOperating(),
                    extra.getLastConfirmedAt(),
                    extra.getAvgFlightMinutes()
            ));
        }

        ManualCityInfo manualInfo = new ManualCityInfo(
                city.getCityName(),
                city.getMainAirportCode(),
                city.getMainAirportName(),
                city.getConsulateContact(),
                city.getCityTags()
        );

        return new AdminCityDetailResponse(
                city.getId(),
                country.getCountryCode(),
                country.getCountryName(),
                manualInfo,
                routeItems
        );
    }

    @Transactional
    public City saveNewCity(AdminCityCreateRequest req) {
        Country country = findCountryOrThrow(req.countryCode());
        String cityName = requireText(req.cityName(), "도시명을 입력해 주세요.");
        String airportCode = normalizeCode(req.mainAirportCode(), 3, "대표 도착 공항 IATA 코드(3자리, 예: KUL)");
        String airportName = requireText(req.mainAirportName(), "대표 도착 공항명을 입력해 주세요.");

        City savedCity = cityRepository.save(City.builder()
                .country(country)
                .cityName(cityName)
                .mainAirportCode(airportCode)
                .mainAirportName(airportName)
                .consulateContact(cleanNullable(req.consulateContact()))
                .cityTags(cleanNullable(req.cityTags()))
                .build());

        applyRouteFlightTimes(savedCity, req.routeFlightTimes());
        return savedCity;
    }

    @Transactional
    public City updateCityManualFields(Long cityId, AdminCityUpdateRequest req) {
        City existing = findCityOrThrow(cityId);
        String cityName = requireText(req.cityName(), "도시명을 입력해 주세요.");
        String airportCode = normalizeCode(req.mainAirportCode(), 3, "대표 도착 공항 IATA 코드(3자리, 예: KUL)");
        String airportName = requireText(req.mainAirportName(), "대표 도착 공항명을 입력해 주세요.");

        City savedCity = cityRepository.save(City.builder()
                .id(existing.getId())
                .country(existing.getCountry())
                .cityName(cityName)
                .mainAirportCode(airportCode)
                .mainAirportName(airportName)
                .consulateContact(cleanNullable(req.consulateContact()))
                .cityTags(cleanNullable(req.cityTags()))
                .build());

        applyRouteFlightTimes(savedCity, req.routeFlightTimes());
        return savedCity;
    }

    /**
     * 노선별 평균 비행시간(분)만 저장·갱신하고, API 관리 필드(operating, lastConfirmedAt)는 그대로 유지
     */
    private void applyRouteFlightTimes(City city, List<RouteFlightTimeInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return;
        }
        String arrCode = city.getMainAirportCode().toUpperCase(Locale.ROOT);

        for (RouteFlightTimeInput input : inputs) {
            if (input == null || input.depAirportCode() == null || input.depAirportCode().isBlank()) {
                continue;
            }
            String depCode = input.depAirportCode().trim().toUpperCase(Locale.ROOT);
            String depName = KOREAN_DEPARTURE_AIRPORTS.getOrDefault(depCode, depCode);
            Integer minutes = (input.avgFlightMinutes() != null && input.avgFlightMinutes() > 0)
                    ? input.avgFlightMinutes()
                    : null;

            airportRouteRepository
                    .findByCity_IdAndDepAirportCodeIgnoreCaseAndArrAirportCodeIgnoreCase(city.getId(), depCode, arrCode)
                    .ifPresentOrElse(
                            existingRoute -> airportRouteRepository.save(AirportRoute.builder()
                                    .id(existingRoute.getId())
                                    .city(city)
                                    .depAirportCode(existingRoute.getDepAirportCode())
                                    .depAirportName(existingRoute.getDepAirportName())
                                    .arrAirportCode(existingRoute.getArrAirportCode())
                                    .direct(existingRoute.isDirect())
                                    .avgFlightMinutes(minutes)
                                    .operating(existingRoute.isOperating())
                                    .lastConfirmedAt(existingRoute.getLastConfirmedAt())
                                    .build()),
                            () -> {
                                if (minutes != null) {
                                    airportRouteRepository.save(AirportRoute.builder()
                                            .city(city)
                                            .depAirportCode(depCode)
                                            .depAirportName(depName)
                                            .arrAirportCode(arrCode)
                                            .direct(true)
                                            .avgFlightMinutes(minutes)
                                            .operating(false)
                                            .lastConfirmedAt(null)
                                            .build());
                                }
                            }
                    );
        }
    }

    private void ensureTelecomTableExists() {
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS country_telecoms (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                "country_id BIGINT NOT NULL UNIQUE, " +
                "internet_restricted BOOLEAN NOT NULL DEFAULT FALSE, " +
                "esim_daily_price INT, " +
                "roaming_summary VARCHAR(500), " +
                "usim_summary VARCHAR(500), " +
                "wifi_summary VARCHAR(500), " +
                "telecom_tip VARCHAR(500)" +
                ")"
        );
    }

    private TelecomRow findTelecomRow(Long countryId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT internet_restricted, esim_daily_price, roaming_summary, usim_summary, wifi_summary, telecom_tip " +
                    "FROM country_telecoms WHERE country_id = ? LIMIT 1",
                    countryId
            );
            if (!rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                boolean restricted = false;
                Object rVal = row.get("internet_restricted");
                if (rVal instanceof Boolean b) {
                    restricted = b;
                } else if (rVal instanceof Number n) {
                    restricted = n.intValue() != 0;
                }
                Integer price = (row.get("esim_daily_price") instanceof Number n) ? n.intValue() : null;
                return new TelecomRow(
                        restricted,
                        price,
                        asString(row.get("roaming_summary")),
                        asString(row.get("usim_summary")),
                        asString(row.get("wifi_summary")),
                        asString(row.get("telecom_tip"))
                );
            }
        } catch (Exception e) {
            log.debug("[관리자 통신 조회] country_telecoms 테이블 미존재 또는 행 없음: {}", e.getMessage());
        }
        return new TelecomRow(false, null, null, null, null, null);
    }

    private void upsertTelecomRow(Long countryId,
                                  boolean internetRestricted,
                                  Integer esimDailyPrice,
                                  String roamingSummary,
                                  String usimSummary,
                                  String wifiSummary,
                                  String telecomTip) {
        ensureTelecomTableExists();
        Integer validPrice = (esimDailyPrice != null && esimDailyPrice > 0) ? esimDailyPrice : null;

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM country_telecoms WHERE country_id = ?",
                Integer.class,
                countryId
        );

        if (count != null && count > 0) {
            jdbcTemplate.update(
                    "UPDATE country_telecoms SET internet_restricted = ?, esim_daily_price = ?, " +
                    "roaming_summary = ?, usim_summary = ?, wifi_summary = ?, telecom_tip = ? " +
                    "WHERE country_id = ?",
                    internetRestricted,
                    validPrice,
                    cleanNullable(roamingSummary),
                    cleanNullable(usimSummary),
                    cleanNullable(wifiSummary),
                    cleanNullable(telecomTip),
                    countryId
            );
        } else {
            jdbcTemplate.update(
                    "INSERT INTO country_telecoms (country_id, internet_restricted, esim_daily_price, " +
                    "roaming_summary, usim_summary, wifi_summary, telecom_tip) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    countryId,
                    internetRestricted,
                    validPrice,
                    cleanNullable(roamingSummary),
                    cleanNullable(usimSummary),
                    cleanNullable(wifiSummary),
                    cleanNullable(telecomTip)
            );
        }
    }

    private Country findCountryOrThrow(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            throw new IllegalArgumentException("국가 코드를 선택해 주세요.");
        }
        return countryRepository.findByCountryCodeIgnoreCase(countryCode.trim())
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 국가 코드입니다: " + countryCode));
    }

    private City findCityOrThrow(Long cityId) {
        if (cityId == null) {
            throw new IllegalArgumentException("도시를 선택해 주세요.");
        }
        return cityRepository.findById(cityId)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 도시 ID입니다: " + cityId));
    }

    private String normalizeCode(String raw, int expectedLen, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(label + "을(를) 입력해 주세요.");
        }
        String code = raw.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("^[A-Z]{" + expectedLen + "}$")) {
            throw new IllegalArgumentException(label + " 형식이 올바르지 않습니다. (영문 " + expectedLen + "자리)");
        }
        return code;
    }

    private String cleanOptionalCode(String raw, int expectedLen, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return normalizeCode(raw, expectedLen, label);
    }

    private String requireText(String raw, String message) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return raw.trim();
    }

    private String cleanNullable(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    private int normalizeBaseUnit(Integer baseUnit, int fallback) {
        if (baseUnit == null) {
            return fallback;
        }
        return baseUnit == 100 ? 100 : 1;
    }

    private String asString(Object val) {
        return val instanceof String s ? s : null;
    }

    private String sanitizeApiText(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw;
        }
        return raw
                .replaceAll("\\s*(?:\\\\r\\\\n|\\\\n|\\\\r|\\r\\n|\\n|\\r)+\\s*", " / ")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    private record TelecomRow(
            boolean internetRestricted,
            Integer esimDailyPrice,
            String roamingSummary,
            String usimSummary,
            String wifiSummary,
            String telecomTip
    ) {
    }
}
