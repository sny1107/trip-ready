package com.tripready.domain.travel;

import com.tripready.domain.airport.entity.AirportRoute;
import com.tripready.domain.airport.repository.AirportRouteRepository;
import com.tripready.domain.exchange.entity.ExchangeRate;
import com.tripready.domain.exchange.repository.ExchangeRateRepository;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CityRepository;
import com.tripready.domain.travel.repository.CountryRepository;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TravelCoreFlowTest extends WebFlowTestSupport {

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private AirportRouteRepository airportRouteRepository;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    private City taipei;

    @BeforeEach
    void setUp() {
        newBrowser();
        airportRouteRepository.deleteAll();
        cityRepository.deleteAll();
        countryRepository.deleteAll();
        exchangeRateRepository.deleteAll();

        Country taiwan = countryRepository.save(Country.builder()
                .countryCode("TW")
                .countryName("대만")
                .countryEngName("Taiwan")
                .currencyCode("TWD")
                .visaFreeDays(90)
                .visaSummary("일반여권 소지자 90일 무비자 체류 가능")
                .entryRequirements("대만 온라인 입국신고서 사전 작성 권장")
                .passportValidityMonths(6)
                .travelAlertLevel("경보 없음")
                .travelAlertRemark("전 지역 안전")
                .embassyContact("주타이베이 대한민국 대표부: +886-2-2758-8320")
                .language("중국어 번체")
                .timeDiffHours(-1)
                .voltage("110V, 60Hz (11자 돼지코 필요)")
                .updatedAt(LocalDateTime.now())
                .build());

        taipei = cityRepository.save(City.builder()
                .country(taiwan)
                .cityName("타이베이")
                .mainAirportCode("TPE")
                .mainAirportName("타오위안 국제공항")
                .build());

        airportRouteRepository.save(AirportRoute.builder()
                .city(taipei)
                .depAirportCode("ICN")
                .depAirportName("인천")
                .arrAirportCode("TPE")
                .direct(true)
                .avgFlightMinutes(155)
                .operating(true)
                .lastConfirmedAt(LocalDateTime.now())
                .build());
    }

    @Test
    void mainTravelPageAndCoreApisWorkWithOpenInViewFalse() throws Exception {
        // 1. 메인 화면 렌더링 확인 (더미 데이터 제거 여부 포함)
        HttpResponse<String> pageRes = get("/maintravel");
        assertThat(pageRes.statusCode()).isEqualTo(200);
        assertThat(pageRes.body()).doesNotContain("아일릿 국");
        assertThat(pageRes.body()).doesNotContain("원희 국제공항");

        // 2. DB 국가 목록 조회 확인
        HttpResponse<String> countriesRes = get("/api/travel/countries");
        assertThat(countriesRes.statusCode()).isEqualTo(200);
        assertThat(countriesRes.body()).contains("\"countryCode\":\"TW\"", "\"countryName\":\"대만\"");

        // 3. 선택한 국가의 도시 목록 조회 확인 (open-in-view=false 환경에서 LazyInitializationException 미발생 검증)
        HttpResponse<String> citiesRes = get("/api/travel/core/cities?countryCode=TW");
        assertThat(citiesRes.statusCode()).isEqualTo(200);
        assertThat(citiesRes.body()).contains("\"cityName\":\"타이베이\"", "\"mainAirportCode\":\"TPE\"");

        // (여행 정보 조회는 로그인한 사람만 가능 → 로그인 후 조회)
        String suffix = String.valueOf(System.nanoTime() % 1_000_000);
        signup("travel" + suffix + "@test.com", "abcd1234", "tr" + suffix, null);
        login("travel" + suffix + "@test.com", "abcd1234");

        // 4. 환율 테이블이 아직 비어 있어도 rollback-only 예외 없이 정상 조회되는지 확인
        HttpResponse<String> infoWithoutRateRes = get("/api/travel/info?countryCode=TW&cityId=" + taipei.getId() + "&stayDays=4");
        assertThat(infoWithoutRateRes.statusCode()).isEqualTo(200);
        assertThat(infoWithoutRateRes.body()).contains("무비자 가능 (최대 90일)", "타오위안 국제공항", "한국보다 1시간 느림 (GMT+8)");

        // 5. 환율 데이터 적재 후 환율 정보까지 함께 반환되는지 확인
        exchangeRateRepository.save(ExchangeRate.builder()
                .currencyCode("TWD")
                .currencyName("대만 달러")
                .baseUnit(1)
                .krwPerUnit(new BigDecimal("43.20"))
                .sourceUpdatedAt(LocalDateTime.now())
                .fetchedAt(LocalDateTime.now())
                .build());

        HttpResponse<String> infoWithRateRes = get("/api/travel/info?countryCode=TW&cityId=" + taipei.getId() + "&stayDays=4");
        assertThat(infoWithRateRes.statusCode()).isEqualTo(200);
        assertThat(infoWithRateRes.body()).contains("대만 달러", "43.20", "esimEstimatedPrice");
    }
}
