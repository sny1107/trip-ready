package com.tripready.domain.travel;

import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** 메인 화면: 보기·국가/도시 선택은 누구나, [여행 정보 조회]는 로그인한 사람만 */
class MainPageLoginGateTest extends WebFlowTestSupport {

    @BeforeEach
    void setUp() {
        newBrowser();
    }

    @Test
    void anonymousCanSeeMainPageAndDropdownLists() throws Exception {
        HttpResponse<String> page = get("/");
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("data-logged-in=\"false\"");

        assertThat(get("/api/travel/countries").statusCode()).isEqualTo(200);
    }

    @Test
    void anonymousTravelInfoApiReturns401() throws Exception {
        assertThat(get("/api/travel/info?countryCode=TW&cityId=1&stayDays=3").statusCode()).isEqualTo(401);
        assertThat(get("/api/travel/alert?countryCode=TW").statusCode()).isEqualTo(401);
        assertThat(get("/api/travel/visa?countryCode=TW").statusCode()).isEqualTo(401);
    }

    @Test
    void anonymousMyPageStillRedirectsToLoginPage() throws Exception {
        HttpResponse<String> res = get("/mypage");
        assertThat(res.statusCode()).isEqualTo(302);
        assertThat(location(res)).endsWith("/login");
    }

    @Test
    void loggedInUserIsMarkedOnMainPage() throws Exception {
        signup("gate@test.com", "abcd1234", "게이트", null);
        login("gate@test.com", "abcd1234");

        HttpResponse<String> page = get("/");
        assertThat(page.body()).contains("data-logged-in=\"true\"");
    }
}
