package com.tripready.domain.member;

import com.tripready.domain.member.repository.UserRepository;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 약관 동의, 로그인 상태 유지(remember-me), 화면 요소(비밀번호 보기 등) */
class MemberExtraFlowTest extends WebFlowTestSupport {

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        newBrowser();
    }

    // ---------- 약관 동의 ----------

    @Test
    void 약관에_동의하지_않으면_가입_불가() throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", "noagree@test.com");
        fields.put("password", "abcd1234");
        fields.put("passwordConfirm", "abcd1234");
        fields.put("nickname", "미동의");
        // agreeTerms, agreePrivacy 없음

        HttpResponse<String> res = multipart("/signup", "/signup", fields, "profileImage", null);
        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body()).contains("이용약관에 동의해 주세요.").contains("개인정보 수집·이용에 동의해 주세요.");
        assertThat(userRepository.existsByEmail("noagree@test.com")).isFalse();
    }

    @Test
    void 하나만_동의해도_가입_불가() throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", "half@test.com");
        fields.put("password", "abcd1234");
        fields.put("passwordConfirm", "abcd1234");
        fields.put("nickname", "반만동의");
        fields.put("agreeTerms", "true");

        HttpResponse<String> res = multipart("/signup", "/signup", fields, "profileImage", null);
        assertThat(res.body()).contains("개인정보 수집·이용에 동의해 주세요.").doesNotContain("이용약관에 동의해 주세요.");
        assertThat(userRepository.existsByEmail("half@test.com")).isFalse();
    }

    @Test
    void 가입하면_약관_동의_시각이_저장된다() throws Exception {
        HttpResponse<String> res = signup("agree@test.com", "abcd1234", "동의함", null);
        assertThat(res.statusCode()).isEqualTo(302);
        assertThat(userRepository.findByEmail("agree@test.com").orElseThrow().getTermsAgreedAt()).isNotNull();
    }

    // ---------- 로그인 상태 유지 ----------

    @Test
    void 로그인_상태_유지를_체크하면_브라우저를_껐다_켜도_로그인() throws Exception {
        signup("keep@test.com", "abcd1234", "유지닉", null);

        HttpResponse<String> login = postForm("/login",
                Map.of("email", "keep@test.com", "password", "abcd1234", "remember-me", "on"), csrfFrom("/login"));
        assertThat(location(login)).doesNotContain("error");
        assertThat(hasCookie("remember-me")).isTrue();

        // 브라우저를 껐다 켠 상황: 세션 쿠키만 사라지고 자동 로그인 쿠키는 남음
        removeCookie("JSESSIONID");
        HttpResponse<String> mypage = get("/mypage/profile");
        assertThat(mypage.statusCode()).isEqualTo(200);
        assertThat(mypage.body()).contains("유지닉");
    }

    @Test
    void 로그인_상태_유지를_안_하면_브라우저를_껐다_켜면_로그아웃() throws Exception {
        signup("nokeep@test.com", "abcd1234", "비유지닉", null);

        login("nokeep@test.com", "abcd1234");
        assertThat(hasCookie("remember-me")).isFalse();

        removeCookie("JSESSIONID");
        assertThat(location(get("/mypage/profile"))).endsWith("/login");
    }

    @Test
    void 로그아웃하면_자동_로그인도_풀린다() throws Exception {
        signup("out@test.com", "abcd1234", "아웃닉", null);
        postForm("/login",
                Map.of("email", "out@test.com", "password", "abcd1234", "remember-me", "on"), csrfFrom("/login"));
        assertThat(hasCookie("remember-me")).isTrue();

        postForm("/logout", Map.of(), csrfFrom("/mypage/profile"));
        assertThat(hasCookie("remember-me")).isFalse();

        removeCookie("JSESSIONID");
        assertThat(location(get("/mypage/profile"))).endsWith("/login");
    }

    // ---------- 화면 요소 ----------

    @Test
    void 화면에_새_요소가_있다() throws Exception {
        String signupPage = get("/signup").body();
        assertThat(signupPage)
                .contains("name=\"agreeTerms\"")
                .contains("name=\"agreePrivacy\"")
                .contains("전체 동의")
                .contains("pw-toggle");

        String loginPage = get("/login").body();
        assertThat(loginPage)
                .contains("name=\"remember-me\"")
                .contains("로그인 상태 유지")
                .contains("pw-toggle");
    }
}
