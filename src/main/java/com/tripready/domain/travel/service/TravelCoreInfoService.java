package com.tripready.domain.travel.service;

import com.tripready.domain.airport.dto.AirportRouteResponse;
import com.tripready.domain.airport.service.AirportRouteService;
import com.tripready.domain.exchange.dto.ExchangeRateResponse;
import com.tripready.domain.exchange.repository.ExchangeRateRepository;
import com.tripready.domain.travel.dto.CityResponse;
import com.tripready.domain.travel.dto.CountryOptionResponse;
import com.tripready.domain.travel.dto.TravelAlertCardResponse;
import com.tripready.domain.travel.dto.TravelCoreInfoResponse;
import com.tripready.domain.travel.dto.TravelCoreInfoResponse.LocalBasicInfoResponse;
import com.tripready.domain.travel.dto.TravelCoreInfoResponse.TelecomInfoResponse;
import com.tripready.domain.travel.dto.VisaEntryCardResponse;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CityRepository;
import com.tripready.domain.travel.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DB 저장 국가/도시 선택지 및 메인 여행 정보(요약 배너 + 핵심 안내 6개 카드 + 통신 안내) 통합 조회 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TravelCoreInfoService {

    private static final int DEFAULT_ESIM_DAILY_UNIT_KRW = 1400;
    private static final int DEFAULT_ESIM_MIN_PRICE_KRW = 3900;

    private final CountryRepository countryRepository;
    private final CityRepository cityRepository;
    private final ExchangeRateRepository exchangeRateRepository;
    private final VisaEntryService visaEntryService;
    private final TravelAlertService travelAlertService;
    private final AirportRouteService airportRouteService;
    private final JdbcTemplate jdbcTemplate;

    /**
     * DB에 등록된 전체 국가 목록 조회 (방문 국가 드롭다운용 - 한글 가나다순 정렬)
     */
    public List<CountryOptionResponse> getAllCountries() {
        Collator koreanCollator = Collator.getInstance(Locale.KOREAN);
        return countryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(CountryOptionResponse::from)
                .sorted(Comparator.comparing(
                        c -> c.countryName() != null ? c.countryName() : "",
                        koreanCollator
                ))
                .toList();
    }

    /**
     * 선택한 국가의 도시 목록 조회 (@Transactional 범위 내에서 Lazy Country 프록시 안전 변환)
     */
    public List<CityResponse> getCitiesByCountry(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return List.of();
        }
        return cityRepository.findByCountry_CountryCodeIgnoreCaseOrderByIdAsc(countryCode.trim())
                .stream()
                .map(CityResponse::from)
                .toList();
    }

    /**
     * 선택한 국가·도시·체류 기간 기준 여행 정보 통합 조회
     */
    public TravelCoreInfoResponse getCoreTravelInfo(String countryCode, Long cityId, int stayDays) {
        if (countryCode == null || countryCode.isBlank()) {
            throw new IllegalArgumentException("방문 국가를 선택해 주세요.");
        }
        if (cityId == null) {
            throw new IllegalArgumentException("방문 도시를 선택해 주세요.");
        }
        if (stayDays < 1 || stayDays > 365) {
            throw new IllegalArgumentException("체류 기간은 1일 이상 365일 이하로 입력해 주세요.");
        }

        Country country = countryRepository.findByCountryCodeIgnoreCase(countryCode.trim())
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 국가 코드입니다: " + countryCode));

        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 도시입니다: " + cityId));

        if (!city.getCountry().getCountryCode().equalsIgnoreCase(country.getCountryCode())) {
            throw new IllegalArgumentException("선택한 국가와 도시 정보가 일치하지 않습니다.");
        }

        // 1~2. 비자 여부 및 필수 입국 서류 (외교부 API 원본의 리터럴 \n 문자열 정제)
        VisaEntryCardResponse visaEntry = sanitizeVisaEntry(
                visaEntryService.getVisaAndEntryInfo(country.getCountryCode(), stayDays)
        );

        // 3. 환율 및 통화 정보 (트랜잭션 rollback-only 방지를 위해 Repository에서 직접 Optional 조회)
        ExchangeRateResponse exchangeRate = findExchangeRateSafely(country.getCurrencyCode());

        // 4. 이용 가능 국제공항 및 비행시간
        AirportRouteResponse airport = airportRouteService.getOperatingRoutesByCity(city.getId());

        // 5. 외교부 여행경보 단계 (도시 관할 총영사관 연락처가 있으면 우선 표시)
        TravelAlertCardResponse rawAlert = travelAlertService.getTravelAlertInfo(country.getCountryCode());
        TravelAlertCardResponse travelAlert = applyCityConsulateIfPresent(rawAlert, city);

        // 6. 현지 기본 정보
        LocalBasicInfoResponse localBasic = buildLocalBasicInfo(country);

        // 7. 현지 통신 및 인터넷 안내 (country_telecoms 테이블 데이터가 있으면 우선 사용, 없으면 기본 계산)
        TelecomInfoResponse telecom = buildTelecomInfo(country, city, stayDays);

        return new TravelCoreInfoResponse(
                country.getCountryCode(),
                country.getCountryName(),
                country.getCountryEngName(),
                city.getId(),
                city.getCityName(),
                stayDays,
                country.getCurrencyCode(),
                visaEntry,
                exchangeRate,
                airport,
                travelAlert,
                localBasic,
                telecom
        );
    }

    private ExchangeRateResponse findExchangeRateSafely(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return null;
        }
        return exchangeRateRepository.findById(currencyCode.trim().toUpperCase())
                .map(ExchangeRateResponse::from)
                .orElse(null);
    }

    private TravelAlertCardResponse applyCityConsulateIfPresent(TravelAlertCardResponse alert, City city) {
        String consulate = city.getConsulateContact();
        String resolvedEmbassy = (consulate != null && !consulate.isBlank())
                ? consulate
                : alert.embassyContact();

        return new TravelAlertCardResponse(
                alert.countryCode(),
                alert.countryName(),
                alert.safe(),
                sanitizeApiText(alert.alertBadgeText()),
                sanitizeApiText(alert.alertHeadline()),
                sanitizeApiText(alert.alertLevel()),
                sanitizeApiText(alert.alertRemark()),
                sanitizeApiText(resolvedEmbassy),
                alert.consularCallCenter(),
                alert.dangMapUrl(),
                alert.updatedAt()
        );
    }

    private VisaEntryCardResponse sanitizeVisaEntry(VisaEntryCardResponse v) {
        return new VisaEntryCardResponse(
                v.countryCode(),
                v.countryName(),
                v.stayDays(),
                v.visaRequired(),
                sanitizeApiText(v.visaBadgeText()),
                sanitizeApiText(v.passportBadgeText()),
                sanitizeApiText(v.visaHeadline()),
                sanitizeApiText(v.visaDetail()),
                sanitizeApiText(v.entryHeadline()),
                sanitizeApiText(v.entryDetail()),
                v.updatedAt()
        );
    }

    /**
     * 외교부 API 등에서 섞여 들어오는 리터럴 "\n", "\r\n" 및 줄바꿈 문자를 깔끔한 구분자(" / ")로 정제
     */
    private String sanitizeApiText(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw;
        }
        return raw
                .replaceAll("\\s*(?:\\\\r\\\\n|\\\\n|\\\\r|\\r\\n|\\n|\\r)+\\s*", " / ")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    private LocalBasicInfoResponse buildLocalBasicInfo(Country country) {
        String language = (country.getLanguage() != null && !country.getLanguage().isBlank())
                ? country.getLanguage()
                : "현지 공용어 정보 확인 필요";

        String voltage = (country.getVoltage() != null && !country.getVoltage().isBlank())
                ? country.getVoltage()
                : "현지 전압 정보 확인 필요";

        Integer timeDiff = country.getTimeDiffHours();
        String timeDiffDisplay = formatTimeDiff(timeDiff);

        return new LocalBasicInfoResponse(language, timeDiff, timeDiffDisplay, voltage);
    }

    private TelecomInfoResponse buildTelecomInfo(Country country, City city, int stayDays) {
        String airportName = (city.getMainAirportName() != null && !city.getMainAirportName().isBlank())
                ? city.getMainAirportName()
                : "현지 국제공항";

        boolean internetRestricted = false;
        int dailyPrice = DEFAULT_ESIM_DAILY_UNIT_KRW;
        String roamingSummary = "SKT · KT · LGU+ · 한국 번호 통화/인증 필수 시 추천";
        String usimSummary = "eSIM 미지원 기기 · 공항 수령 간편";
        String wifiSummary = "3인 이상 동행 · 다기기 동시 접속 시 유리";
        String tipText = String.format("%s 및 %s 주요 역·도심 무료 Wi-Fi 제공 · 출국 전 기기 eSIM 지원 여부 및 로밍 설정 확인 권장",
                airportName, city.getCityName());

        // DB에 country_telecoms 테이블 및 데이터가 존재하는 경우 자동 반영 (엔티티 충돌 방지용 조회)
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT internet_restricted, esim_daily_price, roaming_summary, usim_summary, wifi_summary, telecom_tip " +
                    "FROM country_telecoms WHERE country_id = ? LIMIT 1",
                    country.getId()
            );
            if (!rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                Object restrictedVal = row.get("internet_restricted");
                if (restrictedVal instanceof Boolean b) {
                    internetRestricted = b;
                } else if (restrictedVal instanceof Number n) {
                    internetRestricted = n.intValue() != 0;
                }

                if (row.get("esim_daily_price") instanceof Number priceNum && priceNum.intValue() > 0) {
                    dailyPrice = priceNum.intValue();
                }
                if (row.get("roaming_summary") instanceof String s && !s.isBlank()) {
                    roamingSummary = s;
                }
                if (row.get("usim_summary") instanceof String s && !s.isBlank()) {
                    usimSummary = s;
                }
                if (row.get("wifi_summary") instanceof String s && !s.isBlank()) {
                    wifiSummary = s;
                }
                if (row.get("telecom_tip") instanceof String s && !s.isBlank()) {
                    tipText = s;
                }
            }
        } catch (Exception e) {
            log.debug("[통신 안내 기본값 사용] country_telecoms 조회 생략: {}", e.getMessage());
        }

        int esimPrice = Math.max(DEFAULT_ESIM_MIN_PRICE_KRW, stayDays * dailyPrice);
        String esimSummary = String.format("QR 개통 · 유심 교체 불필요 · 예상 약 %,d원~", esimPrice);
        String usimDesc = String.format("현지 통신사 망 직접 접속 · %s 또는 국내 사전 수령 가능 · 한국 번호 수신 불가", airportName);

        return new TelecomInfoResponse(
                internetRestricted,
                esimPrice,
                esimSummary,
                roamingSummary,
                usimSummary,
                usimDesc,
                wifiSummary,
                tipText
        );
    }

    private String formatTimeDiff(Integer timeDiffHours) {
        if (timeDiffHours == null) {
            return "시차 정보 확인 필요";
        }
        if (timeDiffHours == 0) {
            return "한국과 시차 없음 (GMT+9)";
        }

        int gmtOffset = 9 + timeDiffHours;
        String gmtText = gmtOffset >= 0 ? "GMT+" + gmtOffset : "GMT" + gmtOffset;

        if (timeDiffHours > 0) {
            return "한국보다 " + timeDiffHours + "시간 빠름 (" + gmtText + ")";
        }
        return "한국보다 " + Math.abs(timeDiffHours) + "시간 느림 (" + gmtText + ")";
    }
}
