package com.tripready.domain.admin;

import com.tripready.domain.airport.client.IncheonAirportClient;
import com.tripready.domain.airport.client.KacAirportClient;
import com.tripready.domain.airport.repository.AirportRouteRepository;
import com.tripready.domain.exchange.client.OpenErApiClient;
import com.tripready.domain.exchange.dto.OpenErApiResponse;
import com.tripready.domain.exchange.repository.ExchangeRateRepository;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.domain.mofa.client.MofaAlarmClient;
import com.tripready.domain.mofa.client.MofaEntryClient;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CityRepository;
import com.tripready.domain.travel.repository.CountryRepository;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class AdminTravelFlowTest extends WebFlowTestSupport {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private AirportRouteRepository airportRouteRepository;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    @MockitoBean
    private MofaEntryClient mofaEntryClient;

    @MockitoBean
    private MofaAlarmClient mofaAlarmClient;

    @MockitoBean
    private OpenErApiClient openErApiClient;

    @MockitoBean
    private IncheonAirportClient incheonAirportClient;

    @MockitoBean
    private KacAirportClient kacAirportClient;

    @BeforeEach
    void setUp() {
        newBrowser();
        airportRouteRepository.deleteAll();
        cityRepository.deleteAll();
        countryRepository.deleteAll();
        exchangeRateRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .email("admin@tripready.com")
                .password(passwordEncoder.encode("admin1234"))
                .nickname("총괄관리자")
                .role(Role.ADMIN)
                .build());

        userRepository.save(User.builder()
                .email("user@tripready.com")
                .password(passwordEncoder.encode("user1234"))
                .nickname("일반유저")
                .role(Role.USER)
                .build());
    }

    @Test
    void adminLoginRedirectsToAdminAndNormalUserIsBlocked() throws Exception {
        // 1. 일반 유저 로그인 -> / 로 이동하며 /admin 접근 시 403 차단
        HttpResponse<String> userLogin = login("user@tripready.com", "user1234");
        assertThat(userLogin.statusCode()).isEqualTo(302);
        assertThat(location(userLogin)).endsWith("/");
        assertThat(get("/admin").statusCode()).isEqualTo(403);

        // 2. 관리자 로그인 -> /admin 으로 자동 리다이렉트
        newBrowser();
        HttpResponse<String> adminLogin = login("admin@tripready.com", "admin1234");
        assertThat(adminLogin.statusCode()).isEqualTo(302);
        assertThat(location(adminLogin)).endsWith("/admin");

        // 3. 5개 좌측 대시보드 메뉴 접근 확인
        HttpResponse<String> adminHome = get("/admin");
        assertThat(adminHome.statusCode()).isEqualTo(200);
        assertThat(adminHome.body())
                .contains("회원 관리")
                .contains("공지사항 관리")
                .contains("관리자 계정 관리")
                .contains("서비스 국가 및 지역 추가")
                .contains("서비스 및 지역의 정보 조회 및 수정");

        assertThat(get("/admin/travel/manage").statusCode()).isEqualTo(200);
        assertThat(get("/admin/members").statusCode()).isEqualTo(200);
        assertThat(get("/admin/notices").statusCode()).isEqualTo(200);
        assertThat(get("/admin/accounts").statusCode()).isEqualTo(200);
    }

    @Test
    void adminCanCreateAndUpdateCountryAndCityWhilePreservingApiManagedFields() throws Exception {
        when(openErApiClient.fetchLatestRates()).thenReturn(new OpenErApiResponse(
                "success",
                "KRW",
                1797400000L,
                Map.of("MYR", new BigDecimal("0.0032"))
        ));
        when(incheonAirportClient.fetchActiveDestinationCodes()).thenReturn(Set.of("KUL"));
        when(kacAirportClient.fetchActiveInternationalRoutes()).thenReturn(Set.of());

        login("admin@tripready.com", "admin1234");
        String csrf = metaCsrfFrom("/admin");

        // 1. 신규 서비스 국가(말레이시아 MY) 추가 + 환율 자동 동기화
        String createCountryJson = """
                {
                  "countryCode": "MY",
                  "countryName": "말레이시아",
                  "countryEngName": "Malaysia",
                  "currencyCode": "MYR",
                  "currencyName": "말레이시아 링깃",
                  "currencyBaseUnit": 1,
                  "language": "말레이어, 영어",
                  "timeDiffHours": -1,
                  "voltage": "240V, 50Hz",
                  "embassyContact": "주말레이시아 대사관: +60-3-4251-2336",
                  "passportValidityMonths": 6,
                  "entryRequirements": "MDAC 전자입국카드 사전 제출",
                  "esimDailyPrice": 1500,
                  "internetRestricted": false,
                  "telecomTip": "공항 무료 Wi-Fi 제공"
                }
                """;
        HttpResponse<String> createCountryRes = sendJson("POST", "/api/admin/travel/countries", createCountryJson, csrf);
        assertThat(createCountryRes.statusCode()).isEqualTo(200);
        assertThat(createCountryRes.body()).contains("\"exchangeSynced\":true", "말레이시아");

        // 외교부 API로 수집된 필드가 DB에 들어있다고 가정 세팅
        Country savedMy = countryRepository.findByCountryCodeIgnoreCase("MY").orElseThrow();
        savedMy.updateVisaInfo("말레이시아", "Malaysia", 90, "일반여권 90일 무비자", null);
        savedMy.updateTravelAlert("말레이시아", "Malaysia", "1단계 (여행유의)", "일부 해안 지역", null);
        countryRepository.save(savedMy);

        // 2. 관리자가 직접 관리 항목만 수정해도 외교부 API 필드(90일, 1단계 여행유의)는 절대 덮어써지지 않고 유지됨
        String updateCountryJson = """
                {
                  "countryName": "말레이시아",
                  "countryEngName": "Malaysia",
                  "currencyCode": "MYR",
                  "currencyName": "말레이시아 링깃",
                  "currencyBaseUnit": 1,
                  "language": "말레이어·영어·중국어",
                  "timeDiffHours": -1,
                  "voltage": "240V, 50Hz (3구 어댑터 필수)",
                  "embassyContact": "주말레이시아 대한민국 대사관: +60-3-4251-2336",
                  "passportValidityMonths": 6,
                  "entryRequirements": "입국 3일 전 MDAC 제출 필수",
                  "esimDailyPrice": 1300,
                  "internetRestricted": false,
                  "telecomTip": "그랩(Grab) 앱 한국에서 미리 인증 권장"
                }
                """;
        HttpResponse<String> updateCountryRes = sendJson("PUT", "/api/admin/travel/countries/MY", updateCountryJson, csrf);
        assertThat(updateCountryRes.statusCode()).isEqualTo(200);
        assertThat(updateCountryRes.body())
                .contains("\"visaFreeDays\":90")
                .contains("1단계 (여행유의)")
                .contains("240V, 50Hz (3구 어댑터 필수)")
                .contains("\"esimDailyPrice\":1300");

        // 3. 신규 서비스 지역(쿠알라룸푸르 KUL) 추가 -> 인천공항(ICN) API 운항 확인 자동 매칭 검증
        String createCityJson = """
                {
                  "countryCode": "MY",
                  "cityName": "쿠알라룸푸르",
                  "mainAirportCode": "KUL",
                  "mainAirportName": "쿠알라룸푸르 국제공항",
                  "consulateContact": "",
                  "cityTags": "야경,미식,쇼핑",
                  "routeFlightTimes": [
                    { "depAirportCode": "ICN", "avgFlightMinutes": 400 }
                  ]
                }
                """;
        HttpResponse<String> createCityRes = sendJson("POST", "/api/admin/travel/cities", createCityJson, csrf);
        assertThat(createCityRes.statusCode()).isEqualTo(200);
        assertThat(createCityRes.body()).contains("쿠알라룸푸르", "\"operating\":true", "\"avgFlightMinutes\":400");

        Long cityId = cityRepository.findByMainAirportCodeIgnoreCase("KUL").orElseThrow().getId();

        // 4. 도시 및 평균 비행시간 수정 -> API 운항 상태(operating: true)는 그대로 유지되고 비행시간만 395분으로 갱신
        String updateCityJson = """
                {
                  "cityName": "쿠알라룸푸르",
                  "mainAirportCode": "KUL",
                  "mainAirportName": "쿠알라룸푸르 국제공항",
                  "consulateContact": "주말레이시아 대사관 영사과: +60-3-4251-2336",
                  "cityTags": "페트로나스트윈타워,미식,쇼핑",
                  "routeFlightTimes": [
                    { "depAirportCode": "ICN", "avgFlightMinutes": 395 }
                  ]
                }
                """;
        HttpResponse<String> updateCityRes = sendJson("PUT", "/api/admin/travel/cities/" + cityId, updateCityJson, csrf);
        assertThat(updateCityRes.statusCode()).isEqualTo(200);
        assertThat(updateCityRes.body()).contains("\"operating\":true", "\"avgFlightMinutes\":395");

        // 5. 메인 화면 여행 정보 조회 API(/api/travel/info)에서도 방금 추가·수정한 국가/도시가 즉시 정상 조회됨
        HttpResponse<String> mainInquiryRes = get("/api/travel/info?countryCode=MY&cityId=" + cityId + "&stayDays=5");
        assertThat(mainInquiryRes.statusCode()).isEqualTo(200);
        assertThat(mainInquiryRes.body())
                .contains("쿠알라룸푸르 국제공항")
                .contains("약 6시간 35분")
                .contains("그랩(Grab) 앱 한국에서 미리 인증 권장");
    }

    private String metaCsrfFrom(String page) throws Exception {
        String html = get(page).body();
        Matcher m = Pattern.compile("<meta name=\"_csrf\" content=\"([^\"]+)\"").matcher(html);
        if (m.find()) {
            return m.group(1);
        }
        throw new IllegalStateException("meta _csrf 토큰 없음: " + page);
    }

    private HttpResponse<String> sendJson(String method, String path, String json, String csrf) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .header("X-CSRF-TOKEN", csrf);
        if ("PUT".equalsIgnoreCase(method)) {
            builder.PUT(HttpRequest.BodyPublishers.ofString(json));
        } else {
            builder.POST(HttpRequest.BodyPublishers.ofString(json));
        }
        return browser.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
